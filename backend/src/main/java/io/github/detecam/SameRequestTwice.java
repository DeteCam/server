package io.github.detecam;

import java.util.function.Supplier;

import org.springframework.dao.DataIntegrityViolationException;

/**
 * 폰이 답을 못 받아 같은 요청을 거의 동시에 두 번 보내면, 둘 다 "아직 없다"고 보고 만들려다 늦은 쪽이 DB의 중복 금지에
 * 걸린다. 그때 한 번 더 하면 먼저 만든 것을 찾아 같은 답을 준다.
 */
public final class SameRequestTwice {
    private SameRequestTwice() {
    }

    public static <T> T handle(Supplier<T> work) {
        try {
            return work.get();
        } catch (DataIntegrityViolationException e) {
            return work.get();
        }
    }
}
