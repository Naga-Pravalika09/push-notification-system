package push_notification_system.repository;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import push_notification_system.entity.PushTemplate;

import static org.junit.jupiter.api.Assertions.*;

class PushTemplateRepositoryTest extends RepositoryTestSupport {
    private PushTemplate create(String name) {
        return templates.saveAndFlush(new PushTemplate(name, "Order", "Ready", null));
    }

    @Test
    void hidesDeletedRowsButKeepsHistoryReferences() {
        var t = create("old");
        t.softDelete();
        reload();
        assertTrue(templates.findById(t.getId()).orElseThrow().isDeleted());
        assertTrue(templates.findByIdAndDeletedFalse(t.getId()).isEmpty());
        assertTrue(templates.findByNameAndDeletedFalse("old").isEmpty());
        assertFalse(templates.existsByNameAndDeletedFalse("old"));
        var replacement = create("old");
        assertNotEquals(t.getId(), replacement.getId());
        assertTrue(templates.findById(t.getId()).orElseThrow().isDeleted());
    }

    @Test
    void pagesActiveTemplatesAndExcludesCurrentIdFromDuplicateCheck() {
        var a = create("alpha");
        create("beta").softDelete();
        var c = create("gamma");
        reload();
        var page = templates.findAllByDeletedFalse(PageRequest.of(1, 1, Sort.by("id")));
        assertEquals(2, page.getTotalElements());
        assertEquals(c.getId(), page.getContent().getFirst().getId());
        assertFalse(templates.existsByNameAndDeletedFalseAndIdNot("alpha", a.getId()));
        assertTrue(templates.existsByNameAndDeletedFalseAndIdNot("alpha", c.getId()));
    }

    @Test
    void enforcesUniqueNames() {
        create("order");
        assertThrows(DataIntegrityViolationException.class, () -> create("order"));
    }
}
