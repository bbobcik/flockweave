package cz.auderis.flockweave.integration.mcp;

import cz.auderis.flockweave.identity.enrollment.EnrollmentService;
import cz.auderis.flockweave.identity.enrollment.EnrollmentService.Access;
import io.modelcontextprotocol.common.McpTransportContext;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpStatelessServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.server.McpStatelessSyncServer;
import io.modelcontextprotocol.server.transport.HttpServletStatelessServerTransport;
import io.modelcontextprotocol.spec.McpSchema;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Configuration(proxyBeanMethods = false)
class SessionTools {
    static final String ACCESS = Access.class.getName();

    @Bean
    @Order(1)
    SecurityFilterChain agentSecurity(HttpSecurity http, EnrollmentService service) throws Exception {
        // These endpoints accept no browser session or cookie credentials.
        return http.securityMatcher("/mcp", "/enroll", "/enroll/**")
                .sessionManagement(config -> config.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(config -> config.disable())
                .exceptionHandling(config -> config.authenticationEntryPoint(
                        (request, response, error) -> response.setStatus(401)))
                .authorizeHttpRequests(config -> config
                        .requestMatchers(request -> request.getHeader("Origin") != null).denyAll()
                        .requestMatchers("/enroll", "/enroll/**").permitAll()
                        .anyRequest().access((auth, context) ->
                                new AuthorizationDecision(authorize(context.getRequest(), service))))
                .build();
    }

    private static boolean authorize(HttpServletRequest request, EnrollmentService service) {
        final String header = request.getHeader("Authorization");
        if (header == null || !header.matches("Bearer [0-9a-f]{64}")) {
            return false;
        }
        return service.authenticate(header.substring(7)).map(access -> {
            request.setAttribute(ACCESS, access);
            return true;
        }).orElse(false);
    }

    @Bean
    ServletRegistrationBean<HttpServletStatelessServerTransport> transportRegistration() {
        final HttpServletStatelessServerTransport transport = HttpServletStatelessServerTransport.builder()
                .messageEndpoint("/mcp")
                .contextExtractor(request -> McpTransportContext.create(Map.of(ACCESS, request.getAttribute(ACCESS))))
                .build();
        return new ServletRegistrationBean<>(transport, "/mcp");
    }

    @Bean
    McpStatelessSyncServer sessionServer(ServletRegistrationBean<HttpServletStatelessServerTransport> registration,
            JsonMapper mapper, CommunicationTools communication) {
        return McpServer.sync(registration.getServlet())
                .serverInfo("flockweave", "0.3.0")
                .capabilities(McpSchema.ServerCapabilities.builder().tools(false).build())
                .tools(tool("session_info", "Read the current session and scope", mapper, access ->
                                Map.of("sessionId", access.id(), "researcherId", access.researcherId(),
                                        "projectId", access.projectId(), "capabilities", communication.capabilities())),
                        tool("list_projects", "List projects visible to this session", mapper, access ->
                                List.of(Map.of("id", access.projectId(), "name", access.projectName()))))
                .tools(communication.tools())
                .build();
    }

    private static SyncToolSpecification tool(String name, String description, JsonMapper mapper,
            Function<Access, Object> read) {
        final McpSchema.Tool tool = McpSchema.Tool.builder(name,
                        Map.of("type", "object", "properties", Map.of(), "additionalProperties", false))
                .description(description)
                .build();
        return SyncToolSpecification.builder().tool(tool).callHandler((context, request) -> {
            if (request.arguments() != null && !request.arguments().isEmpty()) {
                return McpSchema.CallToolResult.builder().isError(true).addTextContent("Pass no arguments.").build();
            }
            final Access access = (Access) context.get(ACCESS);
            final String result = mapper.writeValueAsString(read.apply(access));
            return McpSchema.CallToolResult.builder().addTextContent(result).build();
        }).build();
    }
}
