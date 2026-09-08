package com.hotel.booking.payment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Dinh dang response BAT BUOC theo dung tai lieu VNPay: 2 field "RspCode" va
 * "Message" (viet hoa chu cai dau, phan biet hoa/thuong). VNPay doc dung 2
 * ten field nay de biet merchant da xu ly IPN thanh cong hay chua, tu do
 * quyet dinh co goi lai (retry) IPN hay khong - dung @JsonProperty tuong
 * minh vi Jackson mac dinh se serialize thanh "rspCode"/"message" (chu
 * thuong) neu chi dua vao ten getter, sai voi yeu cau cua VNPay.
 */
public class VnpayIpnResponse {

    @JsonProperty("RspCode")
    private final String rspCode;

    @JsonProperty("Message")
    private final String message;

    private VnpayIpnResponse(String rspCode, String message) {
        this.rspCode = rspCode;
        this.message = message;
    }

    public static VnpayIpnResponse of(String code, String message) {
        return new VnpayIpnResponse(code, message);
    }

    public String getRspCode() {
        return rspCode;
    }

    public String getMessage() {
        return message;
    }
}