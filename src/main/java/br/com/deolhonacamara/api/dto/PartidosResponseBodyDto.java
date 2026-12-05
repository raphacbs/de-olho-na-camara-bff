package br.com.deolhonacamara.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PartidosResponseBodyDto {
    @JsonProperty("dados")
    private List<PartidoBodyDto> data;

    @JsonProperty("links")
    private List<LinkDto> links;
}
