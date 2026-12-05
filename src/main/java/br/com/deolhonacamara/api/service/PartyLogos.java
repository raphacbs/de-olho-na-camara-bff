package br.com.deolhonacamara.api.service;

import br.com.deolhonacamara.api.model.PartyEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PartyLogos {

    private static final Pattern CAMARA_ID = Pattern.compile("/partidos/(\\d+)$");

    private PartyLogos() {
    }

    public static List<PartyEntity> onePerAcronym(List<PartyEntity> parties) {
        Map<String, PartyEntity> chosen = new LinkedHashMap<>();
        for (PartyEntity party : parties) {
            String acronym = party.getAcronym() == null ? "" : party.getAcronym();
            PartyEntity current = chosen.get(acronym);
            if (current == null || prefer(party, current) < 0) {
                chosen.put(acronym, party);
            }
        }
        List<PartyEntity> result = new ArrayList<>(chosen.values());
        result.sort(Comparator.comparing(PartyEntity::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));
        return result;
    }

    public static String logo(List<PartyEntity> parties, String partyUri, String acronym) {
        Integer camaraId = camaraId(partyUri);
        if (camaraId != null) {
            for (PartyEntity party : parties) {
                if (camaraId.equals(party.getCamaraId())) {
                    return party.getLogoUrl();
                }
            }
        }
        if (acronym == null) {
            return null;
        }
        return onePerAcronym(parties).stream()
                .filter(party -> acronym.equals(party.getAcronym()))
                .findFirst()
                .map(PartyEntity::getLogoUrl)
                .orElse(null);
    }

    public static Integer camaraId(String partyUri) {
        if (partyUri == null) {
            return null;
        }
        Matcher matcher = CAMARA_ID.matcher(partyUri);
        if (!matcher.find()) {
            return null;
        }
        return Integer.valueOf(matcher.group(1));
    }

    private static int prefer(PartyEntity candidate, PartyEntity current) {
        int exercise = Boolean.compare(Boolean.TRUE.equals(current.getInExercise()), Boolean.TRUE.equals(candidate.getInExercise()));
        if (exercise != 0) {
            return exercise;
        }
        int camara = compareDescNullsLast(candidate.getCamaraId(), current.getCamaraId());
        if (camara != 0) {
            return camara;
        }
        return compareDescNullsLast(candidate.getId(), current.getId());
    }

    private static int compareDescNullsLast(Integer candidate, Integer current) {
        if (candidate == null && current == null) {
            return 0;
        }
        if (candidate == null) {
            return 1;
        }
        if (current == null) {
            return -1;
        }
        return Integer.compare(current, candidate);
    }
}
