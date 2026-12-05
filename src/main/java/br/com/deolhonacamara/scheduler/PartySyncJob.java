package br.com.deolhonacamara.scheduler;

import br.com.deolhonacamara.api.dto.PartidoBodyDto;
import br.com.deolhonacamara.api.dto.PartidoIdBodyDto;
import br.com.deolhonacamara.api.dto.PartidosResponseBodyDto;
import br.com.deolhonacamara.api.model.SyncProgressEntity;
import br.com.deolhonacamara.api.repository.PartyRepository;
import br.com.deolhonacamara.api.service.CamaraDeputadosService;
import br.com.deolhonacamara.api.service.SyncExecutionGate;
import br.com.deolhonacamara.api.service.SyncFlows;
import br.com.deolhonacamara.api.service.SyncHalt;
import br.com.deolhonacamara.api.service.SyncProgressService;
import br.com.deolhonacamara.api.service.SyncRunControl;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Log4j2
public class PartySyncJob {

    private static final LocalDate HISTORY_START = LocalDate.of(1822, 5, 1);

    private final CamaraDeputadosService camaraDeputadosService;
    private final PartyRepository partyRepository;
    private final SyncExecutionGate syncExecutionGate;
    private final SyncProgressService syncProgressService;
    private final SyncRunControl syncRunControl;

    public void syncParties() {
        if (!syncExecutionGate.enter(SyncFlows.PARTIES)) {
            return;
        }
        log.info("Starting party synchronization from Câmara API...");
        SyncProgressEntity execution = null;
        try {
            execution = syncProgressService.getOrCreateCurrentExecution(SyncFlows.PARTIES);
            boolean fresh = execution.getCurrentPage() == null || execution.getCurrentPage() < 1;
            Set<Integer> inExercise = listIds(Map.of("itens", 100));
            if (fresh) {
                partyRepository.clearInExercise();
            }
            int page = fresh ? 1 : execution.getCurrentPage() + 1;
            int count = execution.getProcessedCount() == null ? 0 : execution.getProcessedCount();
            int errors = execution.getErrorCount() == null ? 0 : execution.getErrorCount();
            while (true) {
                syncRunControl.ensureRunning(SyncFlows.PARTIES);
                Map<String, Object> params = new HashMap<>();
                params.put("itens", 100);
                params.put("pagina", page);
                params.put("dataInicio", HISTORY_START.toString());
                params.put("dataFim", LocalDate.now().toString());
                params.put("ordem", "ASC");
                params.put("ordenarPor", "id");
                PartidosResponseBodyDto response = camaraDeputadosService.getPartidos(params);
                if (response == null || response.getData() == null || response.getData().isEmpty()) {
                    break;
                }
                Integer totalPages = null;
                if (response.getLinks() != null) {
                    totalPages = response.getLinks().stream()
                            .filter(link -> "last".equals(link.getRel()))
                            .map(link -> link.getNumberLastPage())
                            .filter(java.util.Objects::nonNull)
                            .findFirst()
                            .orElse(null);
                }
                for (PartidoBodyDto item : response.getData()) {
                    if (item.getId() == null) {
                        continue;
                    }
                    if (saveOne(item, inExercise.contains(item.getId()))) {
                        count++;
                    } else {
                        errors++;
                    }
                }
                syncProgressService.checkpoint(execution, page, totalPages, count, errors, String.valueOf(page), null, null);
                boolean hasNext = response.getLinks() != null
                        && response.getLinks().stream().anyMatch(link -> "next".equals(link.getRel()));
                if (!hasNext) {
                    break;
                }
                page++;
            }
            syncRunControl.ensureRunning(SyncFlows.PARTIES);
            syncProgressService.markExecutionCompleted(SyncFlows.PARTIES, execution.getExecutionId());
            log.info("Party synchronization completed: {} parties updated, {} detail errors.", count, errors);
        } catch (SyncHalt halt) {
            if (execution != null) {
                syncProgressService.markExecutionHalted(SyncFlows.PARTIES, execution.getExecutionId(), halt.getStatus());
            }
            log.info("Party synchronization {}", halt.getStatus());
        } catch (Exception e) {
            log.error("Error syncing parties: ", e);
            if (execution != null) {
                syncProgressService.markExecutionFailed(SyncFlows.PARTIES, execution.getExecutionId());
            }
        } finally {
            syncExecutionGate.release(SyncFlows.PARTIES);
        }
    }

    private Set<Integer> listIds(Map<String, Object> base) {
        Set<Integer> ids = new HashSet<>();
        int page = 1;
        while (true) {
            Map<String, Object> params = new HashMap<>(base);
            params.put("pagina", page);
            PartidosResponseBodyDto response = camaraDeputadosService.getPartidos(params);
            if (response == null || response.getData() == null || response.getData().isEmpty()) {
                break;
            }
            for (PartidoBodyDto item : response.getData()) {
                if (item.getId() != null) {
                    ids.add(item.getId());
                }
            }
            boolean hasNext = response.getLinks() != null
                    && response.getLinks().stream().anyMatch(link -> "next".equals(link.getRel()));
            if (!hasNext) {
                break;
            }
            page++;
        }
        return ids;
    }

    private boolean saveOne(PartidoBodyDto item, boolean inExercise) {
        try {
            var detailResponse = camaraDeputadosService.getPartidoById(item.getId());
            PartidoIdBodyDto detail = detailResponse == null ? null : detailResponse.getData();
            if (detail == null) {
                partyRepository.upsertFromCamara(
                        item.getId(), item.getSigla(), item.getNome(), item.getUri(),
                        null, null, inExercise, true);
                return false;
            }
            partyRepository.upsertFromCamara(
                    item.getId(),
                    first(detail.getSigla(), item.getSigla()),
                    first(detail.getNome(), item.getNome()),
                    first(detail.getUri(), item.getUri()),
                    detail.getUrlLogo(),
                    detail.getNumeroEleitoral(),
                    inExercise,
                    false);
            return true;
        } catch (Exception e) {
            log.warn("Party detail failed for {}: {}", item.getId(), e.getMessage());
            partyRepository.upsertFromCamara(
                    item.getId(), item.getSigla(), item.getNome(), item.getUri(),
                    null, null, inExercise, true);
            return false;
        }
    }

    private static String first(String preferred, String fallback) {
        return preferred != null && !preferred.isBlank() ? preferred : fallback;
    }
}
