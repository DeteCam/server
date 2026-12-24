package io.github.detecam.auth;

import static io.github.detecam.TestApi.fake;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import io.github.detecam.ServerTest;
import io.github.detecam.TestApi;
import io.github.detecam.TestApi.Answer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/** 로그인과 접근 제한(NFR-2). */
@ServerTest
class AccessTest {
    @Autowired
    private TestApi api;
    @Autowired
    private AppUserRepository users;
    @Autowired
    private PasswordEncoder passwords;
    @Autowired
    private JwtEncoder encoder;
    @Autowired
    private JwtDecoder decoder;

    @Test
    void theRightPasswordGivesATokenForOneDay() {
        Answer answer = api.login("  Admin@Example.com ", ServerTest.PASSWORD);
        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.body().get("role").asString()).isEqualTo("admin");
        assertThat(answer.body().get("expires_in").asLong()).isEqualTo(24 * 60 * 60);
        var token = decoder.decode(answer.body().get("access_token").asString());
        assertThat(token.getExpiresAt()).isEqualTo(token.getIssuedAt().plusSeconds(24 * 60 * 60));
    }

    @Test
    void aWrongPasswordAndAnUnknownAccountGetTheSameAnswer() {
        Answer wrong = api.login(ServerTest.ADMIN, "wrong-password");
        assertThat(wrong.status()).isEqualTo(401);
        assertThat(wrong.error()).isEqualTo("unauthorized");
        assertThat(api.login("nobody@example.com", ServerTest.PASSWORD)).isEqualTo(wrong);
    }

    @Test
    void everyOtherAddressNeedsAValidToken() {
        String owner = users.findByEmail(ServerTest.ADMIN).orElseThrow().id().toString();
        Instant now = Instant.now();
        String expired = token(owner, now.minusSeconds(90000), now.minusSeconds(3600));
        String deletedAccount = token(UUID.randomUUID().toString(), now, now.plusSeconds(3600));
        String forged = api.login(ServerTest.ADMIN).replaceAll("\\.[^.]*$", ".AAAA");
        String id = "/inspections/" + UUID.randomUUID();
        for (String token : new String[] {null, expired, deletedAccount, forged}) {
            for (String path : new String[] {"/rooms", "/inspections", id, id + "/outline"}) {
                assertThat(api.get(token, path).status()).as(path).isEqualTo(401);
            }
            for (String path : new String[] {"/rooms", "/inspections", id + "/spots", id + "/observations",
                    id + "/estimates"}) {
                assertThat(api.send(token, HttpMethod.POST, path, TestApi.json("{}")).status()).as(path).isEqualTo(401);
            }
            for (String path : new String[] {id, id + "/outline"}) {
                assertThat(api.send(token, HttpMethod.PUT, path, TestApi.json("{}")).status()).as(path).isEqualTo(401);
            }
        }
        assertThat(api.get(token(owner, now, now.plusSeconds(3600)), "/rooms").status()).isEqualTo(200);
    }

    @Test
    void anInspectorSeesOnlyTheirOwnInspectionsAndAnAdminSeesAll() {
        String owner = api.login(ServerTest.INSPECTOR);
        String other = api.login(anotherInspector());
        String admin = api.login(ServerTest.ADMIN);
        ObjectNode fake = fake("lodging_one_camera.json");
        String path = api.upload(owner, fake);
        String sameRoom = "/inspections?room_id=" + api.get(owner, path).body().at("/room/id");

        Answer refused = api.get(other, path);
        assertThat(refused.status()).isEqualTo(403);
        assertThat(refused.error()).isEqualTo("forbidden");
        assertThat(api.get(other, path + "/outline").status()).isEqualTo(403);
        assertThat(api.get(other, "/inspections").body()).isEmpty();
        assertThat(api.get(other, sameRoom).body()).isEmpty();

        assertThat(api.get(owner, sameRoom).body()).hasSize(1);
        assertThat(api.get(admin, sameRoom).body()).hasSize(1);
        assertThat(api.get(admin, path).body()).isEqualTo(api.get(owner, path).body());
        assertThat(api.get(admin, path + "/outline").status()).isEqualTo(200);
    }

    /** 관리자도 남의 점검은 보기만 한다. */
    @Test
    void nobodyChangesAnInspectionOfSomeoneElse() {
        String owner = api.login(ServerTest.INSPECTOR);
        ObjectNode fake = fake("lodging_one_camera.json");
        String path = api.upload(owner, fake);
        JsonNode before = api.get(owner, path).body();
        for (String token : new String[] {api.login(anotherInspector()), api.login(ServerTest.ADMIN)}) {
            ObjectNode again = ((ObjectNode) fake.get("inspection")).deepCopy();
            again.set("room_id", before.at("/room/id"));
            assertThat(api.post(token, "/inspections", again).status()).isEqualTo(403);
            assertThat(api.put(token, path, fake.get("finish")).status()).isEqualTo(403);
            assertThat(api.put(token, path + "/outline", fake.get("outline")).status()).isEqualTo(403);
            for (String list : new String[] {"spots", "observations", "estimates"}) {
                ObjectNode body = TestApi.json("{}");
                body.set(list, fake.get(list));
                assertThat(api.post(token, path + "/" + list, body).status()).as(list).isEqualTo(403);
            }
        }
        assertThat(api.get(owner, path).body()).isEqualTo(before);
    }

    @Test
    void afterTenWrongPasswordsEvenTheRightOneHasToWait() {
        String email = anotherInspector();
        for (int i = 0; i < LoginAttempts.LIMIT; i++) {
            assertThat(api.login(email, "wrong-password").status()).isEqualTo(401);
        }
        Answer refused = api.login(" " + email.toUpperCase(), ServerTest.PASSWORD);
        assertThat(refused.status()).isEqualTo(429);
        assertThat(refused.error()).isEqualTo("too_many_requests");
        assertThat(api.login(anotherInspector(), ServerTest.PASSWORD).status()).isEqualTo(200);
    }

    @Test
    void theRightPasswordStartsTheCountAgain() {
        String email = anotherInspector();
        for (int i = 0; i < 3 * LoginAttempts.LIMIT; i++) {
            boolean right = i % 5 == 4;
            assertThat(api.login(email, right ? ServerTest.PASSWORD : "wrong-password").status())
                    .isEqualTo(right ? 200 : 401);
        }
    }

    private String anotherInspector() {
        String email = UUID.randomUUID() + "@example.com";
        users.save(new AppUser(email, passwords.encode(ServerTest.PASSWORD), Role.inspector));
        return email;
    }

    private String token(String user, Instant from, Instant until) {
        JwtClaimsSet claims = JwtClaimsSet.builder().subject(user).issuedAt(from).expiresAt(until).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
