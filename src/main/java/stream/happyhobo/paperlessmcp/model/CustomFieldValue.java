package stream.happyhobo.paperlessmcp.model;

import stream.happyhobo.paperlessmcp.api.ApiCustomFieldInstance;

public record CustomFieldValue(Integer fieldId, Object value) {

	public static CustomFieldValue from(ApiCustomFieldInstance field) {
		return new CustomFieldValue(field.field(), field.value());
	}

}
