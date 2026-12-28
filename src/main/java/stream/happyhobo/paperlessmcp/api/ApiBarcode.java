package stream.happyhobo.paperlessmcp.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiBarcode(Integer page, String value, String format) {

}
