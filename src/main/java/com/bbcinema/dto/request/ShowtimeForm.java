package com.bbcinema.dto.request;

import com.bbcinema.entity.enums.ScreenFormat;
import com.bbcinema.entity.enums.ShowLanguage;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Data
public class ShowtimeForm {

    @NotNull(message = "Vui lòng chọn phim")
    private Long movieId;

    @NotNull(message = "Vui lòng chọn phòng")
    private Long roomId;

    @NotNull(message = "Vui lòng chọn ngày bắt đầu")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fromDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate toDate;

    @NotBlank(message = "Vui lòng nhập giờ chiếu")
    private String times;

    @NotNull
    private ScreenFormat format = ScreenFormat.TWO_D;

    private ShowLanguage language;

    private boolean special;
}
