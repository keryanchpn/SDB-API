package com.example.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import java.util.List;

import com.example.dto.ProfilDto;
import com.example.service.ProfilService;

@RestController
@RequestMapping({"/api/v1/profiles", "/api/profils"})
public class ProfilController {

    private final ProfilService profilService;

    public ProfilController(ProfilService profilService) {
        this.profilService = profilService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProfilDto create(@Valid @RequestBody ProfilDto profilDto) {
        return profilService.saveProfil(profilDto);
    }

    @GetMapping
    public List<ProfilDto> findAll() {
        return profilService.findAll();
    }

    @GetMapping("/{id}")
    public ProfilDto findById(@PathVariable Long id) {
        return profilService.findById(id);
    }

    @PutMapping("/{id}")
    public ProfilDto update(@PathVariable Long id, @Valid @RequestBody ProfilDto profilDto) {
        return profilService.update(id, profilDto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        profilService.delete(id);
    }
}
