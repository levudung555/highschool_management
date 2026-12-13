package com.example.highschool_management.model;

import java.util.Date;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class InvalidToken {
    private String id;

    private Date expire_time;
}
