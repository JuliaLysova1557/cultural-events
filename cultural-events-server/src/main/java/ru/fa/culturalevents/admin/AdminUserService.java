package ru.fa.culturalevents.admin;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.fa.culturalevents.common.ServiceException;
import ru.fa.culturalevents.domain.Role;
import ru.fa.culturalevents.domain.RoleCode;
import ru.fa.culturalevents.domain.User;
import ru.fa.culturalevents.repository.RoleRepository;
import ru.fa.culturalevents.repository.UserRepository;

/**
 * Поиск пользователей и изменение их роли и доступа; запрещает администратору ограничить самого себя.
 */
@Service
public class AdminUserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    /**
     * Создаёт сервис.
     * @param userRepository репозиторий пользователей
     * @param roleRepository репозиторий ролей
     */
    public AdminUserService(UserRepository userRepository, RoleRepository roleRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    /**
     * Ищет пользователей по имени или почте с постраничной выдачей.
     * @param query строка поиска, может быть пустой
     * @param page номер страницы с нуля
     * @param size размер страницы
     * @return страница пользователей
     */
    @Transactional(readOnly = true)
    public AdminUserResponse.Page findAll(String query, int page, int size) {
        var users = userRepository.search(
                query == null ? "" : query.strip(),
                PageRequest.of(page, size, Sort.by("createdAt").descending().and(Sort.by("id")))
        );
        return new AdminUserResponse.Page(
                users.getContent().stream().map(AdminUserService::toResponse).toList(),
                users.getNumber(), users.getSize(), users.getTotalElements(), users.getTotalPages()
        );
    }

    /**
     * Меняет роль и признак доступа пользователя и увеличивает версию учётных данных.
     * @param currentAdminId current admin id
     * @param request request
     * @param userId идентификатор пользователя
     * @return обновлённые сведения о пользователе
     * @throws ServiceException 409 при попытке ограничить собственную учётную запись
     */
    @Transactional
    public AdminUserResponse.UserInfo update(
            Long currentAdminId,
            Long userId,
            UpdateUserRequest request
    ) {
        User user = userRepository.findWithRoleById(userId)
                .orElseThrow(() -> new ServiceException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Пользователь не найден"));
        if (userId.equals(currentAdminId)
                && (!request.enabled() || request.role() != RoleCode.ADMIN)) {
            throw new ServiceException(
                    HttpStatus.CONFLICT,
                    "CANNOT_RESTRICT_SELF",
                    "Администратор не может отключить себя или снять собственную роль"
            );
        }
        Role role = roleRepository.findByCode(request.role())
                .orElseThrow(() -> new IllegalStateException("В базе данных отсутствует роль " + request.role()));
        user.setRole(role);
        user.setEnabled(request.enabled());
        return toResponse(user);
    }

    private static AdminUserResponse.UserInfo toResponse(User user) {
        return new AdminUserResponse.UserInfo(
                user.getId(), user.getEmail(), user.getFullName(), user.getRole().getCode(),
                user.isEnabled(), user.getCreatedAt()
        );
    }
}
