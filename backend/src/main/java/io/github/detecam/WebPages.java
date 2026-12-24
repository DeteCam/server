package io.github.detecam;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** 웹 화면의 주소를 바로 열거나 새로 고쳐도 웹의 첫 파일이 나오게 한다. 주소는 web/src/App.tsx와 같다. */
@Configuration
class WebPages implements WebMvcConfigurer {
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        for (String page : new String[] {"/", "/login", "/inspections", "/inspections/{id}"}) {
            registry.addViewController(page).setViewName("forward:/index.html");
        }
    }
}
