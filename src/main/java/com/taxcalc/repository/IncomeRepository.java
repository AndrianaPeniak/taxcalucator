package com.taxcalc.repository;

import com.taxcalc.model.Income;

import java.util.List;
import java.util.Optional;

/**
 * Контракт репозиторію для операцій CRUD з доходами.
 */
public interface IncomeRepository {

    /** Зберігає новий дохід та повертає його з присвоєним id. */
    Income save(Income income);

    /** Оновлює існуючий запис доходу. */
    void update(Income income);

    /** Видаляє дохід за id. */
    void deleteById(long id);

    /** Знаходить дохід за id. */
    Optional<Income> findById(long id);

    /** Повертає всі доходи конкретного платника. */
    List<Income> findAllByPayerId(long payerId);

    /** Видаляє всі доходи платника (використовується при видаленні профілю). */
    void deleteAllByPayerId(long payerId);
}
