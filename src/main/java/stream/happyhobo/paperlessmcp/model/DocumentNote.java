package stream.happyhobo.paperlessmcp.model;

import stream.happyhobo.paperlessmcp.api.ApiNote;

public record DocumentNote(Integer id, String note, String format, String created, String username) {

	public static DocumentNote from(ApiNote note) {
		return new DocumentNote(note.id(), note.note(), note.format(), note.created(),
				(note.user() != null) ? note.user().username() : null);
	}

}
