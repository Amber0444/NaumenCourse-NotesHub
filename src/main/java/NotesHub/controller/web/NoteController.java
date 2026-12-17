package NotesHub.controller.web;

import NotesHub.dto.request.NoteRequest;
import NotesHub.dto.response.NoteDto;
import NotesHub.dto.response.TagDto;
import NotesHub.security.AppUserPrincipal;
import NotesHub.service.NoteService;
import NotesHub.service.TagService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashSet;
import java.util.Set;

@Controller
@RequestMapping("/notes")
@RequiredArgsConstructor
public class NoteController {

	private final NoteService noteService;
	private final TagService tagService;

	@GetMapping
	public String list(@AuthenticationPrincipal AppUserPrincipal principal,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size,
			@RequestParam(required = false) Long tagId,
			@RequestParam(required = false) String q,
			Model model) {
		Long ownerId = principal.getId();
		model.addAttribute("notes", noteService.listMyNotes(ownerId, tagId, q, page, size));
		model.addAttribute("tags", tagService.listTags(ownerId));
		model.addAttribute("selectedTagId", tagId);
		model.addAttribute("query", q == null ? "" : q);
		return "notes/list";
	}

	@GetMapping("/new")
	public String createForm(@AuthenticationPrincipal AppUserPrincipal principal, Model model) {
		Long ownerId = principal.getId();
		model.addAttribute("noteForm", new NoteRequest());
		model.addAttribute("noteId", null);
		model.addAttribute("tags", tagService.listTags(ownerId));
		return "notes/form";
	}

	@PostMapping
	public String create(@AuthenticationPrincipal AppUserPrincipal principal,
			@Valid @ModelAttribute("noteForm") NoteRequest form,
			BindingResult bindingResult,
			Model model,
			RedirectAttributes redirect) {
		Long ownerId = principal.getId();
		if (bindingResult.hasErrors()) {
			model.addAttribute("noteId", null);
			model.addAttribute("tags", tagService.listTags(ownerId));
			return "notes/form";
		}
		noteService.createNote(ownerId, form);
		redirect.addFlashAttribute("success", "Заметка создана");
		return "redirect:/notes";
	}

	@GetMapping("/{id}/edit")
	public String editForm(@AuthenticationPrincipal AppUserPrincipal principal,
			@PathVariable Long id,
			Model model) {
		Long ownerId = principal.getId();
		NoteDto note = noteService.getNote(id, ownerId);
		model.addAttribute("noteForm", toForm(note));
		model.addAttribute("noteId", id);
		model.addAttribute("tags", tagService.listTags(ownerId));
		return "notes/form";
	}

	@PostMapping("/{id}")
	public String update(@AuthenticationPrincipal AppUserPrincipal principal,
			@PathVariable Long id,
			@Valid @ModelAttribute("noteForm") NoteRequest form,
			BindingResult bindingResult,
			Model model,
			RedirectAttributes redirect) {
		Long ownerId = principal.getId();
		if (bindingResult.hasErrors()) {
			model.addAttribute("noteId", id);
			model.addAttribute("tags", tagService.listTags(ownerId));
			return "notes/form";
		}
		noteService.updateNote(id, ownerId, form);
		redirect.addFlashAttribute("success", "Заметка сохранена");
		return "redirect:/notes";
	}

	@PostMapping("/{id}/pin")
	public String togglePin(@AuthenticationPrincipal AppUserPrincipal principal,
			@PathVariable Long id,
			RedirectAttributes redirect) {
		NoteDto note = noteService.togglePinned(id, principal.getId());
		redirect.addFlashAttribute("success", note.isPinned() ? "Заметка закреплена" : "Заметка откреплена");
		return "redirect:/notes";
	}

	@PostMapping("/{id}/delete")
	public String delete(@AuthenticationPrincipal AppUserPrincipal principal,
			@PathVariable Long id,
			RedirectAttributes redirect) {
		noteService.deleteNote(id, principal.getId());
		redirect.addFlashAttribute("success", "Заметка удалена");
		return "redirect:/notes";
	}

	private NoteRequest toForm(NoteDto note) {
		NoteRequest form = new NoteRequest();
		form.setTitle(note.getTitle());
		form.setContent(note.getContent());
		Set<Long> tagIds = new LinkedHashSet<>();
		for (TagDto tag : note.getTags()) {
			tagIds.add(tag.getId());
		}
		form.setTagIds(tagIds);
		return form;
	}
}
