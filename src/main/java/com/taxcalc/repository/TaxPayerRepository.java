package com.taxcalc.repository;

import com.taxcalc.model.TaxPayer;

import java.util.List;
import java.util.Optional;

/**
 * Контракт репозиторію для операцій CRUD з платниками податків.
 */
public interface TaxPayerRepository {

    /** Зберігає нового платника та повертає його з присвоєним id. */
    TaxPayer save(TaxPayer taxPayer);

    /** Оновлює існуючого платника за id. */
    void update(TaxPayer taxPayer);

    /** Видаляє платника за id (разом із усіма його доходами — каскадно). */
    void deleteById(long id);

    /** Знаходить платника за id. */
    Optional<TaxPayer> findById(long id);

    /** Знаходить платника за ІПН. */
    Optional<TaxPayer> findByTaxId(String taxId);

    /** Повертає всіх платників. */
    List<TaxPayer> findAll();
}
