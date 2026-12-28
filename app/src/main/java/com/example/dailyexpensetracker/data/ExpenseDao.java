package com.example.dailyexpensetracker.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Delete;
import androidx.room.Query;
import com.example.dailyexpensetracker.data.Expense;

import java.util.List;

@Dao
public interface ExpenseDao {

    @Insert
    void insert(Expense expense);

    @Delete
    void delete(Expense expense);

    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC")
    List<Expense> getAllExpenses();

    @Query("SELECT COALESCE(SUM(amountPaise), 0) FROM expenses")
    long getTotalExpenses();

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    Expense getExpenseById(int id);

    @androidx.room.Update
    void update(Expense expense);

    @Query("SELECT category, SUM(amountPaise) AS total FROM expenses GROUP BY category")
    List<CategoryTotal> getCategoryTotals();

    @Query("SELECT COUNT(*) FROM expenses WHERE dateMillis >= :startDate AND dateMillis < :endDate")
    int getMonthlyExpenseCount(long startDate, long endDate);

    @Query("SELECT COALESCE(SUM(amountPaise), 0) FROM expenses WHERE dateMillis >= :startDate AND dateMillis < :endDate")
    long getMonthlyTotal(long startDate, long endDate);

    @Query("SELECT category, SUM(amountPaise) AS total " +
            "FROM expenses " +
            "WHERE dateMillis >= :startDate AND dateMillis < :endDate " +
            "GROUP BY category")
    List<CategoryTotal> getMonthlyCategoryTotals(
            long startDate, long endDate
    );
    @Query("SELECT * FROM expenses " +
            "WHERE dateMillis >= :startDate " +
            "AND dateMillis < :endDate " +
            "ORDER BY dateMillis DESC")
    List<Expense> getExpensesBetweenDates(
            long startDate,
            long endDate
    );
}