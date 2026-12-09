package org.delcom.ifs25053proyekpbo2026springboot.config;

import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletResponse;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.ai.AiHttpTransport;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.ai.AiResponseParser;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.ai.AiSamplePlaceGenerator;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.ai.ClaudeRecommendationEngine;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.ai.JdkAiHttpTransport;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.ai.PromptBuilder;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.ai.RuleBasedRecommendationEngine;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.ai.RuleBasedSamplePlaceGenerator;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.presenter.PlacePresenter;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.repository.JdbcPlaceRepository;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.repository.JdbcRecommendationRepository;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.repository.SchemaInitializer;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.security.TokenSigner;
import org.delcom.ifs25053proyekpbo2026springboot.adapter.storage.FileStorage;
import org.delcom.ifs25053proyekpbo2026springboot.domain.repository.IPlaceRepository;
import org.delcom.ifs25053proyekpbo2026springboot.domain.repository.IRecommendationRepository;
import org.delcom.ifs25053proyekpbo2026springboot.domain.repository.IUserRepository;
import org.delcom.ifs25053proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.AuthUseCase;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.PlaceUseCase;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.RecommendationUseCase;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.SamplePlaceUseCase;
import org.delcom.ifs25053proyekpbo2026springboot.usecase.UserUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.databind.ObjectMapper;

import javax.sql.DataSource;
import java.nio.file.Path;
import java.time.Clock;
import java.time.ZoneId;

/**
 * Composition root yang merakit seluruh dependency domain, use case, adapter, dan framework.
 */
@Configuration
public class AppConfig {

    @Bean
    public Clock businessClock() {
        return Clock.system(ZoneId.of("Asia/Jakarta"));
    }

    @Bean
    public TokenSigner tokenSigner(
            @Value("${jajanku.cookie-secret}") String cookieSecret,
            Clock businessClock
    ) {
        return new TokenSigner(cookieSecret, businessClock);
    }

    @Bean
    public FileStorage fileStorage(@Value("${jajanku.upload-dir:./uploads}") String uploadDir) {
        return new FileStorage(Path.of(uploadDir));
    }

    @Bean
    public PlacePresenter placePresenter() {
        return new PlacePresenter();
    }

    @Bean
    public IUserRepository userRepository(DataSource dataSource) {
        return new JdbcUserRepository(dataSource);
    }

    @Bean
    public IPlaceRepository placeRepository(DataSource dataSource) {
        return new JdbcPlaceRepository(dataSource);
    }

    @Bean
    public IRecommendationRepository recommendationRepository(DataSource dataSource) {
        return new JdbcRecommendationRepository(dataSource);
    }

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }

    @Bean
    public PromptBuilder promptBuilder(ObjectMapper objectMapper) {
        return new PromptBuilder(objectMapper);
    }

    @Bean
    public AiResponseParser aiResponseParser(ObjectMapper objectMapper) {
        return new AiResponseParser(objectMapper);
    }

    @Bean
    public AiHttpTransport aiHttpTransport() {
        return new JdkAiHttpTransport();
    }

    @Bean
    public RuleBasedRecommendationEngine ruleBasedRecommendationEngine() {
        return new RuleBasedRecommendationEngine();
    }

    @Bean
    public ClaudeRecommendationEngine claudeRecommendationEngine(
            AiHttpTransport aiHttpTransport,
            PromptBuilder promptBuilder,
            AiResponseParser aiResponseParser,
            ObjectMapper objectMapper,
            @Value("${jajanku.ai.base-url:https://delcom.org/api/v1}") String baseUrl,
            @Value("${jajanku.ai.api-key:}") String apiKey,
            @Value("${jajanku.ai.model:deepseek-v4-flash}") String model
    ) {
        return new ClaudeRecommendationEngine(
                aiHttpTransport, promptBuilder, aiResponseParser, objectMapper, baseUrl, apiKey, model);
    }

    @Bean
    public AiSamplePlaceGenerator aiSamplePlaceGenerator(
            AiHttpTransport aiHttpTransport,
            ObjectMapper objectMapper,
            Clock businessClock,
            @Value("${jajanku.ai.base-url:https://delcom.org/api/v1}") String baseUrl,
            @Value("${jajanku.ai.api-key:}") String apiKey,
            @Value("${jajanku.ai.model:deepseek-v4-flash}") String model
    ) {
        return new AiSamplePlaceGenerator(aiHttpTransport, objectMapper, businessClock, baseUrl, apiKey, model);
    }

    @Bean
    public RuleBasedSamplePlaceGenerator ruleBasedSamplePlaceGenerator(Clock businessClock) {
        return new RuleBasedSamplePlaceGenerator(businessClock);
    }

    @Bean
    public SamplePlaceUseCase samplePlaceUseCase(
            PlaceUseCase placeUseCase,
            AiSamplePlaceGenerator aiSamplePlaceGenerator,
            RuleBasedSamplePlaceGenerator ruleBasedSamplePlaceGenerator
    ) {
        return new SamplePlaceUseCase(placeUseCase, aiSamplePlaceGenerator, ruleBasedSamplePlaceGenerator);
    }

    @Bean
    public AuthUseCase authUseCase(IUserRepository userRepository) {
        return new AuthUseCase(userRepository);
    }

    @Bean
    public PlaceUseCase placeUseCase(
            IPlaceRepository placeRepository,
            IUserRepository userRepository,
            Clock businessClock,
            FileStorage fileStorage
    ) {
        return new PlaceUseCase(placeRepository, userRepository, businessClock, fileStorage::deleteQuietly);
    }

    @Bean
    public UserUseCase userUseCase(
            IUserRepository userRepository,
            IPlaceRepository placeRepository,
            FileStorage fileStorage
    ) {
        return new UserUseCase(userRepository, placeRepository, fileStorage::deleteQuietly);
    }

    @Bean
    public RecommendationUseCase recommendationUseCase(
            IPlaceRepository placeRepository,
            IRecommendationRepository recommendationRepository,
            ClaudeRecommendationEngine claudeEngine,
            RuleBasedRecommendationEngine fallbackEngine,
            PromptBuilder promptBuilder,
            Clock businessClock,
            @Value("${jajanku.ai.daily-quota:10}") int dailyQuota
    ) {
        return new RecommendationUseCase(
                placeRepository,
                recommendationRepository,
                claudeEngine,
                fallbackEngine,
                promptBuilder::buildPreviewText,
                businessClock,
                dailyQuota
        );
    }

    @Bean
    public AuthSession authSession(
            TokenSigner tokenSigner,
            UserUseCase userUseCase,
            @Value("${jajanku.cookie-secure:false}") boolean cookieSecure
    ) {
        return new AuthSession(tokenSigner, userUseCase, cookieSecure);
    }

    @Bean
    public ApplicationRunner schemaAndAdminRunner(
            DataSource dataSource,
            AuthUseCase authUseCase,
            @Value("${jajanku.root.username:}") String rootUsername,
            @Value("${jajanku.root.password:}") String rootPassword,
            @Value("${jajanku.root.fullname:Administrator JajanKu}") String rootFullName
    ) {
        return args -> {
            SchemaInitializer.initialize(dataSource);
            authUseCase.seedAdminIfConfigured(rootUsername, rootPassword, rootFullName);
        };
    }

    @Bean
    public WebMvcConfigurer uploadsWebMvcConfigurer(FileStorage fileStorage) {
        return new WebMvcConfigurer() {
            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {
                registry.addResourceHandler("/uploads/**")
                        .addResourceLocations(fileStorage.rootDir().toUri().toString());
            }
        };
    }

    @Bean
    public FilterRegistrationBean<Filter> uploadsNoSniffFilter() {
        FilterRegistrationBean<Filter> registration = new FilterRegistrationBean<>();
        registration.setFilter((request, response, chain) -> {
            ((HttpServletResponse) response).setHeader("X-Content-Type-Options", "nosniff");
            chain.doFilter(request, response);
        });
        registration.addUrlPatterns("/uploads/*");
        return registration;
    }
}
