
package com.tein.karardefteri.user.controller;

import com.tein.karardefteri.common.exception.InvalidRequestException;
import com.tein.karardefteri.user.dto.UserRequestDTO;
import com.tein.karardefteri.user.dto.UserResponseDTO;
import com.tein.karardefteri.user.entity.User;
import com.tein.karardefteri.user.repository.UserRepository;
import com.tein.karardefteri.user.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Tag(
        name = "Users",
        description = "Kullanıcı yönetimi işlemleri"
)
@SecurityRequirement(name = "sessionCookie")
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final UserRepository userRepository;

    public UserController(
            UserService userService,
            UserRepository userRepository
    ) {
        this.userService = userService;
        this.userRepository = userRepository;
    }

    @Operation(
            summary = "Kullanıcıları listele",
            description = "Kullanıcıları arama metni, aktiflik durumu ve sayfalama seçenekleriyle listeler."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Kullanıcı listesi başarıyla getirildi"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Geçersiz sayfalama parametresi"
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Giriş gerekli"
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Kullanıcı listeleme yetkisi yok"
            )
    })
    @GetMapping
    public Page<UserResponseDTO> getAllUsers(

            @Parameter(description = "Ad veya e-posta üzerinden arama")
            @RequestParam(required = false) String q,

            @Parameter(description = "Aktiflik filtresi")
            @RequestParam(required = false) Boolean active,

            @Parameter(description = "Sayfa numarası (0'dan başlar)")
            @RequestParam(name = "page", required = false) Integer requestedPage,

            @Parameter(description = "Sayfa boyutu (1-100)")
            @RequestParam(name = "size", required = false) Integer requestedSize,

            @Parameter(hidden = true)
            @PageableDefault(
                    size = 10,
                    sort = "id",
                    direction = Sort.Direction.DESC
            ) Pageable pageable

    ) {
        if ((requestedPage != null && requestedPage < 0)
                || (requestedSize != null && (requestedSize < 1 || requestedSize > 100))
                || pageable.getPageNumber() < 0
                || pageable.getPageSize() < 1
                || pageable.getPageSize() > 100) {

            throw new InvalidRequestException(
                    "INVALID_PAGINATION",
                    "Sayfa numarası 0 veya daha büyük, sayfa boyutu 1 ile 100 arasında olmalıdır"
            );
        }

        return userService.getAllUsers(q, active, pageable);
    }

    @Operation(
            summary = "Kullanıcı oluştur",
            description = "Yeni bir kullanıcı oluşturur. Bu işlem ADMIN yetkisi gerektirir."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Kullanıcı başarıyla oluşturuldu"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Geçersiz kullanıcı bilgileri"
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Giriş gerekli"
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Kullanıcı oluşturma yetkisi yok"
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "E-posta adresi zaten kayıtlı"
            )
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponseDTO createUser(
            @Valid @RequestBody UserRequestDTO request
    ) {
        return userService.createUser(request);
    }

    @Operation(
            summary = "Giriş yapan kullanıcıyı getir",
            description = "Aktif oturumdaki kullanıcının bilgilerini getirir."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Kullanıcı bilgileri getirildi"
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Giriş gerekli"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Kullanıcı bulunamadı"
            )
    })
    @GetMapping("/me")
    public UserResponseDTO getCurrentUser(
            Authentication authentication
    ) {
        UserDetails userDetails =
                (UserDetails) authentication.getPrincipal();

        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Kullanıcı bulunamadı"
                        )
                );

        return UserResponseDTO.from(user);
    }

    @Operation(
            summary = "Kullanıcının aktiflik durumunu güncelle",
            description = "Belirtilen kullanıcının aktiflik durumunu değiştirir. ADMIN yetkisi gerektirir."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Kullanıcı aktiflik durumu güncellendi"
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Giriş gerekli"
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "İşlem için yetki yok"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Kullanıcı bulunamadı"
            )
    })
    @PatchMapping("/{id}/active")
    public UserResponseDTO updateUserActiveStatus(
            @Parameter(description = "Durumu güncellenecek kullanıcının UUID değeri")
            @PathVariable UUID id,

            Authentication authentication
    ) {
        User currentUser = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Giriş yapan kullanıcı bulunamadı."
                        )
                );

        return userService.updateUserActiveStatus(
                id,
                currentUser.getId()
        );
    }
}
