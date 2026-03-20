package com.example.backend.controller;

import com.example.backend.dto.BeneficioDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@ActiveProfiles("test")
class BeneficioControllerIT {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    static final String BASE = "/api/v1/beneficios";

    @Test @DisplayName("GET /beneficios returns list")
    void listAll() throws Exception {
        mvc.perform(get(BASE))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$").isArray());
    }

    @Test @DisplayName("POST /beneficios creates and returns 201")
    void create() throws Exception {
        var req = new BeneficioDTO.CreateRequest("Novo", "Desc", new BigDecimal("250"), true);
        mvc.perform(post(BASE)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
           .andExpect(status().isCreated())
           .andExpect(jsonPath("$.nome").value("Novo"))
           .andExpect(jsonPath("$.valor").value(250.0));
    }

    @Test @DisplayName("POST /beneficios with invalid data returns 400")
    void createInvalid() throws Exception {
        var req = new BeneficioDTO.CreateRequest("", null, new BigDecimal("-1"), null);
        mvc.perform(post(BASE)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
           .andExpect(status().isBadRequest());
    }

    @Test @DisplayName("POST /transfer with insufficient balance returns 409")
    void transferInsufficient() throws Exception {
        var req = new BeneficioDTO.TransferRequest(1L, 2L, new BigDecimal("999999"));
        mvc.perform(post(BASE + "/transfer")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
           .andExpect(status().isConflict());
    }

    @Test @DisplayName("POST /transfer happy path returns 204")
    void transferOk() throws Exception {
        var req = new BeneficioDTO.TransferRequest(1L, 2L, new BigDecimal("100"));
        mvc.perform(post(BASE + "/transfer")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
           .andExpect(status().isNoContent());
    }

    @Test @DisplayName("DELETE /beneficios/{id} removes resource")
    void deleteOk() throws Exception {
        // Create first
        var req = new BeneficioDTO.CreateRequest("Temp", null, new BigDecimal("10"), true);
        var result = mvc.perform(post(BASE)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
           .andExpect(status().isCreated())
           .andReturn();
        var resp = mapper.readValue(result.getResponse().getContentAsString(), BeneficioDTO.Response.class);

        mvc.perform(delete(BASE + "/" + resp.id()))
           .andExpect(status().isNoContent());

        mvc.perform(get(BASE + "/" + resp.id()))
           .andExpect(status().isNotFound());
    }
}
