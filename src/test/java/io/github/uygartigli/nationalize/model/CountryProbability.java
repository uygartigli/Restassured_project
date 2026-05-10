package io.github.uygartigli.nationalize.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Maps a single country prediction: { "country_id": "US", "probability": 0.08 }
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class CountryProbability {

    @JsonProperty("country_id")
    private String countryId;
    private double probability;

    public String getCountryId()   { return countryId; }
    public double getProbability() { return probability; }

    public void setCountryId(String countryId)     { this.countryId = countryId; }
    public void setProbability(double probability)  { this.probability = probability; }
}
