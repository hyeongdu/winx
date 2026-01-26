package com.lge.winx.old.feature.commoncode;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import com.lge.winx.old.feature.commoncode.dto.CommonCodeDto;

@RestController
@RequestMapping("/v1/admin/common-codes")
@RequiredArgsConstructor
public class CommonCodeController {

    private final CommonCodeService commonCodeService;

    @GetMapping("/{type}")
    public ResponseEntity<List<CommonCodeDto>> getList(@PathVariable String type) {
        return ResponseEntity.ok(commonCodeService.getList(type));
    }

    @PostMapping("/{type}")
    public ResponseEntity<CommonCodeDto> create(@PathVariable String type, @RequestBody CommonCodeDto dto) {
        return ResponseEntity.ok(commonCodeService.save(type, dto));
    }

    @PutMapping("/{type}/{id}")
    public ResponseEntity<CommonCodeDto> update(@PathVariable String type, @PathVariable Integer id,
            @RequestBody CommonCodeDto dto) {
        dto.setId(id);
        return ResponseEntity.ok(commonCodeService.save(type, dto));
    }

    @DeleteMapping("/{type}/{id}")
    public ResponseEntity<Void> delete(@PathVariable String type, @PathVariable Integer id) {
        commonCodeService.delete(type, id);
        return ResponseEntity.ok().build();
    }
}
