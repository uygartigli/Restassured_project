package io.github.uygartigli.nationalize.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * Maps one element of the batch response array:
 * { "count": 1234, "name": "James", "country": [ ... ] }
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class NationalizePrediction {

    private int count;
    private String name;
    private List<CountryProbability> country;

    public int getCount()                     { return count; }
    public String getName()                   { return name; }
    public List<CountryProbability> getCountry() { return country; }

    public void setCount(int count)                        { this.count = count; }
    public void setName(String name)                       { this.name = name; }
    public void setCountry(List<CountryProbability> country) { this.country = country; }
}
