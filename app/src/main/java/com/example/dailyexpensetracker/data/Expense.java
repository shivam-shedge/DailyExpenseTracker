package com.example.dailyexpensetracker.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "expenses")
public class Expense {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public long amountPaise;
    public String category;
    public String note;
    public long dateMillis;

    public Expense(long amountPaise, String category,
                   String note, long dateMillis) {

        this.amountPaise = amountPaise;
        this.category = category;
        this.note = note;
        this.dateMillis = dateMillis;
    }
}