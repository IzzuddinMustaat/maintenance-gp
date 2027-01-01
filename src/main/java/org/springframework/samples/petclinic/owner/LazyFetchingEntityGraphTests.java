package org.springframework.samples.petclinic.owner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.lang.reflect.Field;
import java.util.Collection;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PersistenceUnitUtil;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
// Note: In Spring Boot 4.1, @AutoConfigureMockMvc resides in boot.webmvc.test.autoconfigure
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.samples.petclinic.vet.Vet;
import org.springframework.samples.petclinic.vet.VetRepository;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class LazyFetchingEntityGraphTests {

	@Autowired
	private OwnerRepository ownerRepository;

	@Autowired
	private VetRepository vetRepository;

	@Autowired
	private EntityManagerFactory entityManagerFactory;

	@Autowired
	private MockMvc mockMvc;

	@Test
	void ac1_shouldConfigureLazyFetchTypeOnEntityAssociations() throws NoSuchFieldException {
		Field ownerPets = Owner.class.getDeclaredField("pets");
		Field petVisits = Pet.class.getDeclaredField("visits");
		Field vetSpecialties = Vet.class.getDeclaredField("specialties");

		assertThat(ownerPets.getAnnotation(OneToMany.class).fetch()).isEqualTo(FetchType.LAZY);
		assertThat(petVisits.getAnnotation(OneToMany.class).fetch()).isEqualTo(FetchType.LAZY);
		assertThat(vetSpecialties.getAnnotation(ManyToMany.class).fetch()).isEqualTo(FetchType.LAZY);
	}

	@Test
	void ac2_shouldNotEagerlyLoadPetsOrVisitsWhenSearchingOwners() {
		PersistenceUnitUtil persistenceUtil = entityManagerFactory.getPersistenceUnitUtil();

		Page<Owner> owners = ownerRepository.findByLastNameStartingWith("Davis", PageRequest.of(0, 5));

		assertThat(owners.getContent()).isNotEmpty();
		for (Owner owner : owners.getContent()) {
			assertThat(persistenceUtil.isLoaded(owner, "pets")).isFalse();
		}
	}

	@Test
	void ac3_shouldLoadOwnerPetsAndVisitsViaEntityGraphWithoutLazyInitializationException() throws Exception {
		PersistenceUnitUtil persistenceUtil = entityManagerFactory.getPersistenceUnitUtil();

		Owner owner = ownerRepository.findById(6).orElseThrow();

		assertThat(persistenceUtil.isLoaded(owner, "pets")).isTrue();
		assertThat(owner.getPets()).isNotEmpty();
		for (Pet pet : owner.getPets()) {
			assertThat(persistenceUtil.isLoaded(pet, "type")).isTrue();
			assertThat(persistenceUtil.isLoaded(pet, "visits")).isTrue();
			assertThat(pet.getVisits()).isNotNull();
		}

		// Verify Thymeleaf owner details and pet edit views render without LazyInitializationException
		mockMvc.perform(get("/owners/6"))
			.andExpect(status().isOk())
			.andExpect(model().attributeExists("owner"))
			.andExpect(view().name("owners/ownerDetails"));

		mockMvc.perform(get("/owners/6/pets/7/edit"))
			.andExpect(status().isOk())
			.andExpect(model().attributeExists("pet"))
			.andExpect(view().name("pets/createOrUpdatePetForm"));
	}

	@Test
	void ac4_shouldLoadVetSpecialtiesForHtmlJsonAndXmlEndpoints() throws Exception {
		PersistenceUnitUtil persistenceUtil = entityManagerFactory.getPersistenceUnitUtil();

		Collection<Vet> vets = vetRepository.findAll();
		assertThat(vets).isNotEmpty();
		for (Vet vet : vets) {
			assertThat(persistenceUtil.isLoaded(vet, "specialties")).isTrue();
			assertThat(vet.getSpecialties()).isNotNull();
		}

		// Verify HTML directory page
		mockMvc.perform(get("/vets.html"))
			.andExpect(status().isOk())
			.andExpect(view().name("vets/vetList"));

		// Verify JSON API serialization
		mockMvc.perform(get("/vets").accept(MediaType.APPLICATION_JSON))
			.andExpect(status().isOk())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
			.andExpect(jsonPath("$.vetList[0].specialties").exists());

		// Verify XML API serialization
		mockMvc.perform(get("/vets").accept(MediaType.APPLICATION_XML))
			.andExpect(status().isOk())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML));
	}

}
