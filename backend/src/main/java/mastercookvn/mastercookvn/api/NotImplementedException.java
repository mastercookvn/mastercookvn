package mastercookvn.mastercookvn.api;

public final class NotImplementedException extends RuntimeException {
	public NotImplementedException() {
		super("API đang ở giai đoạn duyệt hợp đồng; chưa triển khai nghiệp vụ.");
	}
}
