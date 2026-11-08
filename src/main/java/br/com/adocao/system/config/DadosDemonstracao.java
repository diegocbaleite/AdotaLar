package br.com.adocao.system.config;

import br.com.adocao.system.enums.StatusAnimal;
import br.com.adocao.system.model.Abrigo;
import br.com.adocao.system.model.Animal;
import br.com.adocao.system.model.NecessidadeRacao;
import br.com.adocao.system.repository.AbrigoRepository;
import br.com.adocao.system.repository.AnimalRepository;
import br.com.adocao.system.repository.NecessidadeRacaoRepository;
import lombok.AllArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

// Povoa o banco vazio do ambiente local. Ativado apenas por demo.dados=true (desligado no application.properties).
@AllArgsConstructor
@Component
@ConditionalOnProperty(name = "demo.dados", havingValue = "true")
public class DadosDemonstracao implements ApplicationRunner {

    private final AbrigoRepository abrigoRepository;
    private final AnimalRepository animalRepository;
    private final NecessidadeRacaoRepository necessidadeRepository;

    @Override
    public void run(ApplicationArguments args) {
        if (animalRepository.count() > 0) {
            return;
        }

        Abrigo patas = abrigo("Patas Felizes", "(65) 3333-1000", "Rua das Flores, 120, Cuiabá - MT", "contato@patasfelizes.exemplo");
        Abrigo lar = abrigo("Lar dos Bichos", "(65) 3333-2000", "Av. do Parque, 45, Várzea Grande - MT", "ola@lardosbichos.exemplo");

        campanha(patas, "Ração para cães adultos", 200);
        campanha(patas, "Ração para filhotes", 60);
        campanha(lar, "Ração para gatos", 120);

        animal(patas, "Thor", "Cão", "Golden Retriever", 4, "thor", StatusAnimal.DISPONIVEL,
                "Grandalhão carinhoso, adora crianças e passeios longos.");
        animal(patas, "Pipoca", "Cão", "Sem raça definida", 2, "pipoca", StatusAnimal.DISPONIVEL,
                "Curiosa e cheia de energia, aprende comandos rapidinho.");
        animal(lar, "Bento", "Cão", "Beagle", 3, "bento", StatusAnimal.DISPONIVEL,
                "Farejador de primeira e ótimo companheiro de sofá.");
        animal(lar, "Nina", "Cão", "Border Collie", 5, "nina", StatusAnimal.DISPONIVEL,
                "Muito inteligente, precisa de espaço e brincadeiras todos os dias.");
        animal(patas, "Paçoca", "Cão", "Sem raça definida", 6, "pacoca", StatusAnimal.DISPONIVEL,
                "Foi resgatado da rua e hoje só quer um lar tranquilo e carinho.");
        animal(lar, "Luna", "Gato", "Siamês", 2, "luna", StatusAnimal.DISPONIVEL,
                "Conversadeira, gosta de colo e de acompanhar a família pela casa.");
        animal(patas, "Simba", "Gato", "Pelo longo", 1, "simba", StatusAnimal.DISPONIVEL,
                "Jovem brincalhão e dorminhoco, se dá bem com outros gatos.");
        animal(lar, "Frajola", "Gato", "Sem raça definida", 4, "frajola", StatusAnimal.DISPONIVEL,
                "Calmo e observador, ideal para apartamento.");
        animal(patas, "Mel", "Gato", "Sem raça definida", 3, "mel", StatusAnimal.DISPONIVEL,
                "Um pouco tímida no começo, depois não sai de perto.");
        animal(lar, "Algodão", "Coelho", "Doméstico", 2, "algodao", StatusAnimal.DISPONIVEL,
                "Dócil e silencioso, gosta de feno fresco e de explorar a sala.");
        animal(lar, "Nescau", "Gato", "Sem raça definida", 7, "nescau", StatusAnimal.ADOTADO,
                "Já encontrou uma família, mas segue aqui para inspirar novas adoções.");
    }

    private Abrigo abrigo(String nome, String telefone, String endereco, String email) {
        Abrigo abrigo = new Abrigo();
        abrigo.setNome(nome);
        abrigo.setTelefone(telefone);
        abrigo.setEndereco(endereco);
        abrigo.setEmail(email);
        // Chave fictícia, em domínio reservado: serve apenas para demonstrar o fluxo de doação.
        abrigo.setChavePix(email);
        return abrigoRepository.save(abrigo);
    }

    private void campanha(Abrigo abrigo, String descricao, int metaKg) {
        NecessidadeRacao necessidade = new NecessidadeRacao();
        necessidade.setAbrigo(abrigo);
        necessidade.setDescricao(descricao);
        necessidade.setMetaKg(metaKg);
        necessidadeRepository.save(necessidade);
    }

    private void animal(Abrigo abrigo, String nome, String especie, String raca, int idade,
                        String foto, StatusAnimal status, String descricao) {
        Animal animal = new Animal();
        animal.setAbrigo(abrigo);
        animal.setNome(nome);
        animal.setEspecie(especie);
        animal.setRaca(raca);
        animal.setDataNascimento(LocalDate.now().minusYears(idade));
        animal.setDescricao(descricao);
        // Arquivo estático servido pelo front-end, em public/demo.
        animal.setFotoUrl("/demo/" + foto + ".jpg");
        animal.setStatus(status);
        animalRepository.save(animal);
    }
}
