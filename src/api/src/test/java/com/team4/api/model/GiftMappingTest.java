package com.team4.api.model;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test de mapare JPA: persista cele 4 entitati intr-o baza H2 in-memory
 * si verifica relatiile dintre ele (FK-uri + colectiile bidirectionale).
 * Ruleaza fara PostgreSQL/Docker: mvnw test
 */
@DataJpaTest
class GiftMappingTest {

    @Autowired
    private TestEntityManager em;

    @Test
    void persistaSiLeagaToateEntitatile() {
        // given - un sender, un receiver, un joc si un item al jocului
        Player sender = em.persist(new Player("alice", "alice@example.com", "hash-alice"));
        Player receiver = em.persist(new Player("bob", "bob@example.com", "hash-bob"));
        Game game = em.persist(new Game("Chess", "1.0.0"));
        Item item = em.persist(new Item("Golden Pawn", game));

        // when - alice ii trimite item-ul lui bob
        Gift gift = em.persist(new Gift(sender, receiver, item));
        em.flush();
        em.clear(); // golim contextul ca sa fortam un reload real din DB

        // then - cadoul se reincarca cu toate relatiile intacte
        Gift found = em.find(Gift.class, gift.getId());
        assertThat(found).isNotNull();
        assertThat(found.getStatus()).isEqualTo(GiftStatus.SENT);
        assertThat(found.getSender().getUsername()).isEqualTo("alice");
        assertThat(found.getReceiver().getUsername()).isEqualTo("bob");
        assertThat(found.getItem().getName()).isEqualTo("Golden Pawn");
        assertThat(found.getItem().getGame().getName()).isEqualTo("Chess");

        // si - colectiile @OneToMany de pe Player sunt populate corect
        Player reloadedSender = em.find(Player.class, sender.getId());
        assertThat(reloadedSender.getSentGifts()).hasSize(1);
        assertThat(reloadedSender.getReceivedGifts()).isEmpty();

        Player reloadedReceiver = em.find(Player.class, receiver.getId());
        assertThat(reloadedReceiver.getReceivedGifts()).hasSize(1);
        assertThat(reloadedReceiver.getSentGifts()).isEmpty();

        // si - jocul isi vede item-ul prin colectia @OneToMany
        Game reloadedGame = em.find(Game.class, game.getId());
        assertThat(reloadedGame.getItems()).hasSize(1);
    }
}
