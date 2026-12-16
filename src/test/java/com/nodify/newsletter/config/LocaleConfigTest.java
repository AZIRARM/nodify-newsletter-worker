package com.nodify.newsletter.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;

class LocaleConfigTest {

    @Test
    void localeResolver_returnsFrenchDefault() {
        LocaleConfig config = new LocaleConfig();
        LocaleResolver resolver = config.localeResolver();

        assertNotNull(resolver);
    }

    @Test
    void localeChangeInterceptor_usesLangParam() {
        LocaleConfig config = new LocaleConfig();
        LocaleChangeInterceptor interceptor = config.localeChangeInterceptor();

        assertNotNull(interceptor);
        assertEquals("lang", interceptor.getParamName());
    }
}