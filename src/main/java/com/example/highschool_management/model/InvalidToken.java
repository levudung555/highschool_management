package com.example.highschool_management.model;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

@Getter
@Setter
@Builder
public class InvalidToken {
    private String id;

    private Date expire_time;

}
