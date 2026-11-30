package com.example.mimimimetr.dto;

import com.example.mimimimetr.entities.Cat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CatDto {
    private long id;
    private String name;
    private String picture;
    private int popularity;

    public static CatDto from(Cat cat) {
        return new CatDto(cat.getId(), cat.getName(), cat.getPicture(), cat.getPopularity());
    }
}
