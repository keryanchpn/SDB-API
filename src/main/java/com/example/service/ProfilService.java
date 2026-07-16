package com.example.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.dao.ProfilRepository;
import com.example.dto.ProfilDto;
import com.example.entity.Profil;
import com.example.common.ResourceNotFoundException;
import com.example.util.DtoEntityUtil;

import java.util.List;

@Service
public class ProfilService {

    private final ProfilRepository profilRepository;

    public ProfilService(ProfilRepository profilRepository) {
        this.profilRepository = profilRepository;
    }

    @Transactional
    public ProfilDto saveProfil(ProfilDto profilDto) {
        Profil profil = DtoEntityUtil.toEntity(profilDto);
        Profil saved = profilRepository.save(profil);
        profilDto.setId(saved.getId());
        return profilDto;
    }

    @Transactional(readOnly = true)
    public List<ProfilDto> findAll() {
        return profilRepository.findAll().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ProfilDto findById(Long id) {
        return toDto(getRequired(id));
    }

    @Transactional
    public ProfilDto update(Long id, ProfilDto profilDto) {
        Profil profil = getRequired(id);
        profil.setName(profilDto.getName());
        return toDto(profil);
    }

    @Transactional
    public void delete(Long id) {
        profilRepository.delete(getRequired(id));
    }

    private Profil getRequired(Long id) {
        return profilRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Profil", id));
    }

    private ProfilDto toDto(Profil profil) {
        ProfilDto dto = new ProfilDto();
        dto.setId(profil.getId());
        dto.setName(profil.getName());
        return dto;
    }
}
