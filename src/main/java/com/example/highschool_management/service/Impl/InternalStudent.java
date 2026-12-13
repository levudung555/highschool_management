package com.example.highschool_management.service.impl;

import com.example.highschool_management.dto.response.TongHopResponses.HocSinh;
import java.util.Map;

record InternalStudent(long id, HocSinh response, Map<String, Object> snapshot) {}
