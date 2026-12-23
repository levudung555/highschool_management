package com.example.highschool_management.controller;

import com.example.highschool_management.dto.request.ApDungCotMauRequest;
import com.example.highschool_management.dto.request.CauHinhMonLopRequest;
import com.example.highschool_management.dto.request.LuuCotMauRequest;
import com.example.highschool_management.dto.response.CauHinhMonLopResponse;
import com.example.highschool_management.dto.response.CotMauResponse;
import com.example.highschool_management.dto.response.KetQuaApDungCotMau;
import com.example.highschool_management.dto.response.KetQuaLuuCotMau;
import com.example.highschool_management.service.CauHinhMonLopService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class CauHinhMonLopController {
    private final CauHinhMonLopService cauHinhMonLopService;

    @GetMapping("/terms/{termId}/subjects/{subjectId}/slots")
    public List<CotMauResponse> layMauCot(
            @PathVariable("termId") long termId,
            @PathVariable("subjectId") long subjectId
    ){
        return cauHinhMonLopService.layMauCot(termId, subjectId);
    }
    @PutMapping("/terms/{termId}/slot-templates")
    public KetQuaApDungCotMau apDungCotMau(
            @PathVariable("termId") long termId,
            @Valid @RequestBody ApDungCotMauRequest request
    ) {
        return cauHinhMonLopService.apDungCotMau(termId, request);
    }

    @PutMapping("/terms/{termId}/subjects/{subjectId}/slots/{code}")
    public KetQuaLuuCotMau luuCotMau(
            @PathVariable("termId") long termId,
            @PathVariable("subjectId") long subjectId,
            @PathVariable("code") String code,
            @Valid @RequestBody LuuCotMauRequest request
    ){
        return cauHinhMonLopService.luuCotMau(termId, subjectId, code, request);
    }
    @DeleteMapping("/terms/{termId}/subjects/{subjectId}/slots/{slotId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void xoaCotMau(
            @PathVariable("termId") long termId,
            @PathVariable("subjectId") long subjectId,
            @PathVariable("slotId") long slotId
    ) {
        cauHinhMonLopService.xoaCotMau(termId, subjectId, slotId);
    }

    @GetMapping("/classes/{classId}/offerings")
    public CauHinhMonLopResponse layCauHinhLop(
            @PathVariable("classId") long classId,
            @RequestParam("termId") long termId){
        return cauHinhMonLopService.layCauHinhLop(classId, termId);
    }
    @PutMapping("/classes/{classId}/offerings")
    public CauHinhMonLopResponse luuCauHinhLop(
            @PathVariable("classId") long classId,
            @Valid @RequestBody CauHinhMonLopRequest request){
        return cauHinhMonLopService.luuCauHinhLop(classId, request);
    }

}
