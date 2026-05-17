package com.taxcalc.repository;

import com.taxcalc.model.FopGroup;
import com.taxcalc.model.TaxPayer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Інтеграційні тести репозиторію платників з in-memory SQLite.
 */
class TaxPayerRepositoryImplTest {

    private TaxPayerRepositoryImpl repository;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabaseConfig.setup();
        repository = new TaxPayerRepositoryImpl();
    }

    private TaxPayer sample(String taxId) {
        return new TaxPayer("Іван Петренко", taxId, 1, false, FopGroup.NONE);
    }

    // ── save ──────────────────────────────────────────────────────────────────

    @Test
    void save_newPayer_assignsId() {
        TaxPayer saved = repository.save(sample("1234567899"));
        assertTrue(saved.getId() > 0);
    }

    @Test
    void save_newPayer_persistsAllFields() {
        TaxPayer payer = new TaxPayer("Марія Коваль", "3256789126", 3, true, FopGroup.GROUP_3);
        repository.save(payer);

        TaxPayer loaded = repository.findById(payer.getId()).orElseThrow();
        assertEquals("Марія Коваль",  loaded.getFullName());
        assertEquals("3256789126",    loaded.getTaxId());
        assertEquals(3,               loaded.getChildrenCount());
        assertTrue(loaded.isExempt());
        assertEquals(FopGroup.GROUP_3, loaded.getFopGroup());
    }

    // ── update ────────────────────────────────────────────────────────────────

    @Test
    void update_existingPayer_changesFields() {
        TaxPayer payer = repository.save(sample("1234567899"));
        payer.setFullName("Нове Ім'я");
        payer.setChildrenCount(5);
        repository.update(payer);

        TaxPayer updated = repository.findById(payer.getId()).orElseThrow();
        assertEquals("Нове Ім'я", updated.getFullName());
        assertEquals(5, updated.getChildrenCount());
    }

    // ── deleteById ────────────────────────────────────────────────────────────

    @Test
    void deleteById_existingPayer_removesFromDb() {
        TaxPayer payer = repository.save(sample("1234567899"));
        repository.deleteById(payer.getId());
        assertTrue(repository.findById(payer.getId()).isEmpty());
    }

    // ── findById ──────────────────────────────────────────────────────────────

    @Test
    void findById_notExisting_returnsEmpty() {
        assertTrue(repository.findById(9999L).isEmpty());
    }

    // ── findByTaxId ───────────────────────────────────────────────────────────

    @Test
    void findByTaxId_existing_returnsCorrect() {
        repository.save(sample("1234567899"));
        Optional<TaxPayer> found = repository.findByTaxId("1234567899");
        assertTrue(found.isPresent());
        assertEquals("1234567899", found.get().getTaxId());
    }

    @Test
    void findByTaxId_notExisting_returnsEmpty() {
        assertTrue(repository.findByTaxId("0000000000").isEmpty());
    }

    // ── findAll ───────────────────────────────────────────────────────────────

    @Test
    void findAll_multiplePayers_returnsAll() {
        repository.save(sample("1112223335"));
        repository.save(sample("2223334442"));
        repository.save(sample("3334445550"));
        assertEquals(3, repository.findAll().size());
    }

    @Test
    void findAll_empty_returnsEmptyList() {
        assertTrue(repository.findAll().isEmpty());
    }
}
