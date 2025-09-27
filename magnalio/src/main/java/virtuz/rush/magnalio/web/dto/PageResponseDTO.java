package virtuz.rush.magnalio.web.dto;

import lombok.Data;

import java.util.List;

/**
 * DTO genérico para respuestas paginadas
 */
@Data
public class PageResponseDTO<T> {
    private List<T> content;
    private int totalPages;
    private long totalElements;
    private int number;
    private int size;
    private boolean first;
    private boolean last;
    
    public static <T> PageResponseDTO<T> of(org.springframework.data.domain.Page<T> page) {
        PageResponseDTO<T> dto = new PageResponseDTO<>();
        dto.setContent(page.getContent());
        dto.setTotalPages(page.getTotalPages());
        dto.setTotalElements(page.getTotalElements());
        dto.setNumber(page.getNumber());
        dto.setSize(page.getSize());
        dto.setFirst(page.isFirst());
        dto.setLast(page.isLast());
        return dto;
    }
}