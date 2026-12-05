package br.com.deolhonacamara.api.service;

import br.com.deolhonacamara.api.model.PartyEntity;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PartyLogosTest {

    @Test
    void keepsOneRowPerAcronymPreferringThePartyInExercise() {
        PartyEntity historical = party(1, "PL", 100, false, "old.gif");
        PartyEntity current = party(2, "PL", 200, true, "new.gif");
        PartyEntity other = party(3, "PT", 300, true, "pt.gif");

        List<PartyEntity> listed = PartyLogos.onePerAcronym(List.of(historical, current, other));

        assertEquals(List.of("new.gif", "pt.gif"), listed.stream().map(PartyEntity::getLogoUrl).toList());
    }

    @Test
    void fallsBackToHighestCamaraIdWhenNoneIsInExercise() {
        PartyEntity older = party(1, "PL", 100, false, "old.gif");
        PartyEntity newer = party(2, "PL", 250, false, "newer.gif");

        List<PartyEntity> listed = PartyLogos.onePerAcronym(List.of(older, newer));

        assertEquals("newer.gif", listed.get(0).getLogoUrl());
    }

    @Test
    void logoFollowsTheUriEvenWhenAnotherRowOfTheSameAcronymIsCanonical() {
        PartyEntity historical = party(1, "PL", 100, false, "old.gif");
        PartyEntity current = party(2, "PL", 200, true, "new.gif");

        String logo = PartyLogos.logo(
                List.of(historical, current),
                "https://dadosabertos.camara.leg.br/api/v2/partidos/100",
                "PL");

        assertEquals("old.gif", logo);
    }

    @Test
    void missingLogoStaysNullAndAcronymIsTheFallbackWithoutUri() {
        PartyEntity withoutLogo = party(1, "PSTU", 10, false, null);

        assertNull(PartyLogos.logo(List.of(withoutLogo), null, "PSTU"));
        assertNull(PartyLogos.onePerAcronym(List.of(withoutLogo)).get(0).getLogoUrl());
    }

    private static PartyEntity party(int id, String acronym, int camaraId, boolean inExercise, String logo) {
        return PartyEntity.builder()
                .id(id)
                .acronym(acronym)
                .name(acronym)
                .camaraId(camaraId)
                .inExercise(inExercise)
                .logoUrl(logo)
                .build();
    }
}
