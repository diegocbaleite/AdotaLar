package br.com.adocao.system.mapper;

import br.com.adocao.system.dto.AnimalRequestDTO;
import br.com.adocao.system.dto.AnimalResponseDTO;
import br.com.adocao.system.enums.UnidadeIdade;
import br.com.adocao.system.model.Animal;

import java.time.LocalDate;
import java.time.Period;

public class AnimalMapper {

    private AnimalMapper() {
    }

    public static Animal toEntity(AnimalRequestDTO dto) {

        if (dto == null) {
            return null;
        }

        Animal animal = new Animal();

        animal.setNome(dto.nome());
        animal.setEspecie(dto.especie());
        animal.setRaca(dto.raca());
        animal.setDataNascimento(dataNascimento(dto.idade(), dto.unidadeIdade()));
        animal.setDescricao(dto.descricao());
        animal.setFotoUrl(dto.fotoUrl());

        // Sem status informado, mantém o padrão DISPONIVEL da entidade.
        if (dto.status() != null) {
            animal.setStatus(dto.status());
        }

        return animal;
    }

    public static AnimalResponseDTO toResponse(Animal animal) {

        if (animal == null) {
            return null;
        }

        Long idAbrigo = animal.getAbrigo() != null
                ? animal.getAbrigo().getIdAbrigo()
                : null;

        int idadeMeses = idadeEmMeses(animal.getDataNascimento());

        return new AnimalResponseDTO(
                animal.getId(),
                idAbrigo,
                animal.getNome(),
                animal.getEspecie(),
                animal.getRaca(),
                idadeMeses / 12,
                idadeMeses,
                formatarIdade(idadeMeses),
                animal.getDescricao(),
                animal.getFotoUrl(),
                animal.getStatus()
        );
    }

    public static LocalDate dataNascimento(Integer idade, UnidadeIdade unidade) {
        LocalDate hoje = LocalDate.now();
        return unidade == UnidadeIdade.MESES ? hoje.minusMonths(idade) : hoje.minusYears(idade);
    }

    // Indica se a idade informada corresponde à data já gravada, na unidade escolhida.
    public static boolean mesmaIdade(LocalDate dataNascimento, Integer idade, UnidadeIdade unidade) {
        int meses = idadeEmMeses(dataNascimento);
        return unidade == UnidadeIdade.MESES ? meses == idade : meses / 12 == idade;
    }

    public static int idadeEmMeses(LocalDate dataNascimento) {
        if (dataNascimento == null) {
            return 0;
        }
        return (int) Math.max(0, Period.between(dataNascimento, LocalDate.now()).toTotalMonths());
    }

    public static String formatarIdade(int meses) {
        if (meses == 0) {
            return "Menos de 1 mês";
        }

        int anos = meses / 12;
        int resto = meses % 12;

        String textoMeses = resto == 1 ? "1 mês" : resto + " meses";

        if (anos == 0) {
            return textoMeses;
        }

        String textoAnos = anos == 1 ? "1 ano" : anos + " anos";

        return resto == 0 ? textoAnos : textoAnos + " e " + textoMeses;
    }
}
