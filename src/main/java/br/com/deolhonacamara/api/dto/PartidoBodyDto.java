package br.com.deolhonacamara.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PartidoBodyDto {
    private Integer id;
    private String sigla;
    private String nome;
    private String uri;
}
