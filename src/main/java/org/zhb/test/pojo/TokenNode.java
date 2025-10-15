package org.zhb.test.pojo;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@EqualsAndHashCode
@Data
@NoArgsConstructor
public class TokenNode {
    @JsonProperty(value = "T2str")
    public String T2str;
    @JsonProperty(value = "F4str")
    public String F4str;
    @JsonProperty(value = "H1str")
    public String H1str;
    //    public int TO;
    @JsonProperty(value = "id")
    public long id;
    public TokenNode(String t2, String f4, String h1) {
        this.T2str = t2;
        this.F4str = f4;
        this.H1str = h1;
    }

}

