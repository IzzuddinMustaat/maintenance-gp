
package org.springframework.samples.petclinic.vet;

import java.util.List;
import java.util.Collection;
import java.util.Collections;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
class VetController {

	private final VetRepository vetRepository;

	public VetController(VetRepository vetRepository) {
		this.vetRepository = vetRepository;
	}

	@GetMapping("/vets.html")
	public String showVetList(@RequestParam(defaultValue = "1") int page,
			@RequestParam(required = false) String specialty, Model model, RedirectAttributes redirectAttributes) {

		if (page < 1) {
			redirectAttributes.addAttribute("page", 1);
			if (specialty != null && !specialty.isBlank()) {
				redirectAttributes.addAttribute("specialty", specialty);
			}
			return "redirect:/vets.html";
		}

		Collection<Vet> allVets = vetRepository.findAll();

		// Get all available specialities for the dropdown
		List<String> specialties = allVets.stream()
			.flatMap(vet -> vet.getSpecialties().stream())
			.map(Specialty::getName)
			.distinct()
			.sorted()
			.collect(Collectors.toList());

		// Filter veterinarians by selected speciality
		List<Vet> filteredVets = allVets.stream()
			.filter(vet -> specialty == null || specialty.isBlank()
					|| vet.getSpecialties().stream().anyMatch(s -> s.getName().equalsIgnoreCase(specialty)))
			.collect(Collectors.toList());

		// Pagination
		int pageSize = 5;
		Pageable pageable = PageRequest.of(page - 1, pageSize);

		int start = (int) pageable.getOffset();
		int end = Math.min(start + pageSize, filteredVets.size());

		List<Vet> pageContent = start >= filteredVets.size() ? Collections.emptyList()
				: filteredVets.subList(start, end);

		Page<Vet> paginated = new PageImpl<>(pageContent, pageable, filteredVets.size());

		if (page > Math.max(paginated.getTotalPages(), 1)) {
			redirectAttributes.addAttribute("page", 1);
			if (specialty != null && !specialty.isBlank()) {
				redirectAttributes.addAttribute("specialty", specialty);
			}
			return "redirect:/vets.html";
		}

		model.addAttribute("currentPage", page);
		model.addAttribute("totalPages", paginated.getTotalPages());
		model.addAttribute("totalItems", paginated.getTotalElements());
		model.addAttribute("listVets", paginated.getContent());
		model.addAttribute("specialties", specialties);
		model.addAttribute("selectedSpecialty", specialty);

		return "vets/vetList";
	}

	@GetMapping("/vets")
	public @ResponseBody Vets showResourcesVetList() {
		Vets vets = new Vets();
		vets.getVetList().addAll(this.vetRepository.findAll());
		return vets;
	}

}
