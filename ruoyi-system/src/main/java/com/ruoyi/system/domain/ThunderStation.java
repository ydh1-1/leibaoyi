package com.ruoyi.system.domain;

import java.math.BigDecimal;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 雷暴监测站。 */
public class ThunderStation extends BaseEntity
{
    private static final long serialVersionUID = 1L;
    private Long stationId;
    @NotBlank @Size(max = 32) @Pattern(regexp = "[A-Za-z0-9._:-]+")
    private String stationCode;
    @NotBlank @Size(max = 64)
    private String stationName;
    /** 所属机场ID（V1 单机场） */
    private Long airportId;
    @NotNull @DecimalMin("-180") @DecimalMax("180")
    private BigDecimal longitude;
    @NotNull @DecimalMin("-90") @DecimalMax("90")
    private BigDecimal latitude;
    @Size(max = 255)
    private String address;
    @Pattern(regexp = "0|1")
    private String status;

    public Long getStationId() { return stationId; }
    public void setStationId(Long stationId) { this.stationId = stationId; }
    public String getStationCode() { return stationCode; }
    public void setStationCode(String stationCode) { this.stationCode = stationCode; }
    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }
    public Long getAirportId() { return airportId; }
    public void setAirportId(Long airportId) { this.airportId = airportId; }
    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
