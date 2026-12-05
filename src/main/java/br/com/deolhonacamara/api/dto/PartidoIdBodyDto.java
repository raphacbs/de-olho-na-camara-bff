package br.com.deolhonacamara.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PartidoIdBodyDto {
    private Integer id;
    private String sigla;
    private String nome;
    private String uri;
    private String urlLogo;
    private Integer numeroEleitoral;
}
