package com.example.MaDemo;

import com.example.dto.ProfilDto;
import com.example.common.ResourceNotFoundException;
import com.example.service.ProfilService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class ProfilServiceTest {

    @Autowired
    private ProfilService profilService;

    @Test
    void createReadAndDeleteProfil() {
        ProfilDto request = new ProfilDto();
        request.setName("Test Profil");

        ProfilDto created = profilService.saveProfil(request);

        assertThat(created.getId()).isNotNull();
        assertThat(profilService.findById(created.getId()).getName()).isEqualTo("Test Profil");

        profilService.delete(created.getId());

        assertThatThrownBy(() -> profilService.findById(created.getId()))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
