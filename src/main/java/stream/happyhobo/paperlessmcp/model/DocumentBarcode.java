package stream.happyhobo.paperlessmcp.model;

import stream.happyhobo.paperlessmcp.api.ApiBarcode;

public record DocumentBarcode(Integer page, String value, String format) {

	public static DocumentBarcode from(ApiBarcode barcode) {
		return new DocumentBarcode(barcode.page(), barcode.value(), barcode.format());
	}

}
