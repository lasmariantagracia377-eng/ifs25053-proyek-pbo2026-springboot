package org.delcom.ifs25053proyekpbo2026springboot.config;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.ai.AiHttpTransport;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.ai.AiResponseParser;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.ai.AiSamplePlaceGenerator;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.ai.ClaudeRecommendationEngine;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.ai.PromptBuilder;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.ai.RuleBasedRecommendationEngine;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.ai.RuleBasedSamplePlaceGenerator;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.presenter.PlacePresenter;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.security.TokenSigner;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.storage.FileStorage;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25053proyekpbo2026springboot.domain.repository.IPlaceRepository;
import org.delcom.ifs25053proyekpbo2026springboot.domain.repository.IRecommendationRepository;
import org.delcom.ifs25053proyekpbo2026springboot.domain.repository.IUserRepository;
import org.delcom.ifs25053proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.AuthUseCase;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.PlaceUseCase;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.RecommendationUseCase;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.SamplePlaceUseCase;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.UserUseCase;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.support.StaticWebApplicationContext;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.time.Clock;
import java.time.ZoneId;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AppConfigTest {

    @Test
    void wiresAllBeansRunsSchemaAndAdminSeedAndConfiguresUploadsFilter(@TempDir Path tempDir) throws Exception {
        AppConfig cfg = new AppConfig();
        Clock clock = cfg.businessClock();
        assertThat(clock.getZone()).isEqualTo(ZoneId.of("Asia/Jakarta"));

        TokenSigner signer = cfg.tokenSigner("0123456789abcdef0123456789abcdef", clock);
        FileStorage storage = cfg.fileStorage(tempDir.toString());
        PlacePresenter presenter = cfg.placePresenter();

        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        ds.setUser("sa");
        ds.setPassword("");

        IUserRepository userRepo = cfg.userRepository(ds);
        IPlaceRepository placeRepo = cfg.placeRepository(ds);
        IRecommendationRepository recoRepo = cfg.recommendationRepository(ds);
        ObjectMapper mapper = cfg.objectMapper();
        PromptBuilder promptBuilder = cfg.promptBuilder(mapper);
        AiResponseParser parser = cfg.aiResponseParser(mapper);
        AiHttpTransport transport = cfg.aiHttpTransport();
        RuleBasedRecommendationEngine fallback = cfg.ruleBasedRecommendationEngine();
        ClaudeRecommendationEngine claude = cfg.claudeRecommendationEngine(
                transport, promptBuilder, parser, mapper, "http://localhost:1", "", "claude-haiku-4-5");

        AuthUseCase authUseCase = cfg.authUseCase(userRepo);
        PlaceUseCase placeUseCase = cfg.placeUseCase(placeRepo, userRepo, clock, storage);
        UserUseCase userUseCase = cfg.userUseCase(userRepo, placeRepo, storage);
        RecommendationUseCase recoUseCase = cfg.recommendationUseCase(
                placeRepo, recoRepo, claude, fallback, promptBuilder, clock, 10);
        AiSamplePlaceGenerator aiSampleGen = cfg.aiSamplePlaceGenerator(
                transport, mapper, clock, "https://delcom.org/api/v1", "", "deepseek-v4-flash");
        RuleBasedSamplePlaceGenerator ruleSampleGen = cfg.ruleBasedSamplePlaceGenerator(clock);
        SamplePlaceUseCase sampleUseCase = cfg.samplePlaceUseCase(placeUseCase, aiSampleGen, ruleSampleGen);
        AuthSession authSession = cfg.authSession(signer, userUseCase, false);

        assertThat(presenter).isNotNull();
        assertThat(placeUseCase).isNotNull();
        assertThat(recoUseCase).isNotNull();
        assertThat(sampleUseCase).isNotNull();
        assertThat(authSession).isNotNull();

        ApplicationRunner runner = cfg.schemaAndAdminRunner(ds, authUseCase, "root", "rootpass", "Root Admin");
        runner.run(new DefaultApplicationArguments());
        assertThat(userRepo.findByUsername("root")).isPresent()
                .get().extracting(u -> u.role()).isEqualTo(Role.ADMIN);

        WebMvcConfigurer webMvc = cfg.uploadsWebMvcConfigurer(storage);
        StaticWebApplicationContext ctx = new StaticWebApplicationContext();
        ctx.refresh();
        ResourceHandlerRegistry registry = new ResourceHandlerRegistry(ctx, null);
        webMvc.addResourceHandlers(registry);
        assertThat(registry.hasMappingForPattern("/uploads/**")).isTrue();

        FilterRegistrationBean<Filter> filterReg = cfg.uploadsNoSniffFilter();
        assertThat(filterReg.getUrlPatterns()).contains("/uploads/*");
        MockHttpServletRequest req = new MockHttpServletRequest();
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = (r, s) -> {};
        filterReg.getFilter().doFilter(req, res, chain);
        assertThat(res.getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
    }
}
