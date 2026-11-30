package com.example.mimimimetr.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PairDto {
    private boolean finished;
    private CatDto cat1;
    private CatDto cat2;
    private int answered;
    private int total;
    private int progress;
}
