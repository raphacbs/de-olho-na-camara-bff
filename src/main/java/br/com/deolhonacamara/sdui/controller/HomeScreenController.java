package br.com.deolhonacamara.sdui.controller;

import br.com.deolhonacamara.api.service.JwtService;
import br.com.deolhonacamara.sdui.model.ClientInfo;
import br.com.deolhonacamara.sdui.service.ExpensesScreenService;
import br.com.deolhonacamara.sdui.service.HomeScreenService;
import br.com.deolhonacamara.sdui.service.PoliticiansScreenService;
import br.com.deolhonacamara.sdui.service.PropositionsScreenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import net.coelho.deolhonacamara.api.SduiApi;
import net.coelho.deolhonacamara.api.model.HomeScreenResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.Year;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@RestController
@RequiredArgsConstructor
@Log4j2
public class HomeScreenController implements SduiApi {

    private final HomeScreenService homeScreenService;
    private final JwtService jwtService;
    private final PoliticiansScreenService politiciansScreenService;
    private final PropositionsScreenService propositionsScreenService;
    private final ExpensesScreenService expensesScreenService;

    @Override
    public ResponseEntity<HomeScreenResponse> getHomeScreen(
            String authorization,
            Integer ano,
            String xAppVersion, String xAppPlatform, String xOSVersion,
            String xDeviceModel, String xDeviceId, String xAppLanguage) {
        var clientInfo = ClientInfo.of(xAppVersion, xAppPlatform, xOSVersion, xDeviceModel, xDeviceId, xAppLanguage);
        log.info("Fetching SDUI home screen [client={}]", clientInfo);
        var rawToken = authorization != null ? authorization : getAuthorizationHeader();
        var userId = jwtService.extractUserId(rawToken);
        var cleanToken = rawToken != null ? rawToken.replace("Bearer ", "") : "";
        var userEmail = jwtService.extractUsername(cleanToken);
        int year = (ano == null) ? Year.now().getValue() : ano;
        var screen = homeScreenService.buildHomeScreen(userId, userEmail, year);
        return ResponseEntity.ok(screen);
    }

    @Override
    public ResponseEntity<HomeScreenResponse> getSduiPoliticiansScreen(
            String authorization,
            String name, String party, String state, Boolean isFollowed,
            Integer year, Integer page, Integer size,
            String xAppVersion, String xAppPlatform, String xOSVersion,
            String xDeviceModel, String xDeviceId, String xAppLanguage) {
        var clientInfo = ClientInfo.of(xAppVersion, xAppPlatform, xOSVersion, xDeviceModel, xDeviceId, xAppLanguage);
        log.info("Fetching SDUI politicians screen [client={}]", clientInfo);
        var rawToken = authorization != null ? authorization : getAuthorizationHeader();
        UUID userId = jwtService.extractUserId(rawToken);

        Map<String, Object> filters = new HashMap<>();
        if (name != null && !name.isBlank()) filters.put("name", name);
        if (party != null && !party.isBlank()) filters.put("party", splitCsv(party));
        if (state != null && !state.isBlank()) filters.put("state", splitCsv(state));
        if (isFollowed != null) filters.put("isFollowed", isFollowed);
        if (year != null) filters.put("year", year);

        int p = page != null ? page : 0;
        int s = size != null ? size : 20;

        var screen = politiciansScreenService.buildPoliticiansScreen(userId, filters, p, s);
        return ResponseEntity.ok(screen);
    }

    @Override
    public ResponseEntity<HomeScreenResponse> getSduiPropositionsScreen(
            String authorization,
            Integer politicianId, List<String> types, List<String> statuses,
            LocalDate startDate, LocalDate endDate, Integer page, Integer size,
            String xAppVersion, String xAppPlatform, String xOSVersion,
            String xDeviceModel, String xDeviceId, String xAppLanguage) {
        var clientInfo = ClientInfo.of(xAppVersion, xAppPlatform, xOSVersion, xDeviceModel, xDeviceId, xAppLanguage);
        log.info("Fetching SDUI propositions screen [client={}]", clientInfo);
        int p = page != null ? page : 0;
        int s = size != null ? size : 20;
        var screen = propositionsScreenService.buildPropositionsScreen(
                politicianId, types, statuses, startDate, endDate, p, s);
        return ResponseEntity.ok(screen);
    }

    @Override
    public ResponseEntity<HomeScreenResponse> getSduiPropositionDetailScreen(
            String authorization,
            Integer id,
            String xAppVersion, String xAppPlatform, String xOSVersion,
            String xDeviceModel, String xDeviceId, String xAppLanguage) {
        var clientInfo = ClientInfo.of(xAppVersion, xAppPlatform, xOSVersion, xDeviceModel, xDeviceId, xAppLanguage);
        log.info("Fetching SDUI proposition detail screen for id {} [client={}]", id, clientInfo);
        var screen = propositionsScreenService.buildPropositionDetailScreen(id);
        return ResponseEntity.ok(screen);
    }

    @Override
    public ResponseEntity<HomeScreenResponse> getSduiPoliticianExpensesScreen(
            String authorization,
            Integer id, Integer year, Integer month, Integer page, Integer size,
            String xAppVersion, String xAppPlatform, String xOSVersion,
            String xDeviceModel, String xDeviceId, String xAppLanguage) {
        var clientInfo = ClientInfo.of(xAppVersion, xAppPlatform, xOSVersion, xDeviceModel, xDeviceId, xAppLanguage);
        log.info("Fetching SDUI expenses screen for politician {} [client={}]", id, clientInfo);
        int p = page != null ? page : 0;
        int s = size != null ? size : 20;
        var screen = expensesScreenService.buildExpensesScreen(id, year, month, p, s);
        return ResponseEntity.ok(screen);
    }

    private static List<String> splitCsv(String value) {
        return java.util.Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(part -> !part.isEmpty())
                .toList();
    }

    private String getAuthorizationHeader() {
        var attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) return null;
        HttpServletRequest req = attrs.getRequest();
        return req != null ? req.getHeader("Authorization") : null;
    }
}
