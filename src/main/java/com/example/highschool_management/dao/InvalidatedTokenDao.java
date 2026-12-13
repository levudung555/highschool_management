package com.example.highschool_management.dao;

import com.example.highschool_management.model.InvalidToken;

public interface InvalidatedTokenDao {
    boolean existsbyId(String id);

    void save(InvalidToken invalidToken);
}
