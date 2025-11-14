package dev.ifrs.model;

import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class Produto {
    private Integer id;
    private String nome;
    private Double preco;
}
