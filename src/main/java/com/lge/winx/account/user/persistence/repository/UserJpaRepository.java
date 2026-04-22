package com.lge.winx.account.user.persistence.repository;

import com.lge.winx.account.user.persistence.entity.User;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserJpaRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String mailAddr);

    Optional<User> findByUserCode(String userCode);

    List<User> findByEmployeeNumberIn(Collection<String> employeeNumbers);

    List<User> findAllByUserCodeIn(List<String> userCodes);

    @Query("select u.id from User u where lower(u.name) like lower(concat('%', :keyword, '%'))")
    List<Long> findIdsByNameContaining(@Param("keyword") String keyword);

    @Query(
            "select distinct u.id from User u left join Department d on u.departmentCode = d.code "
                    + "where lower(u.name) like lower(concat('%', :keyword, '%')) "
                    + "or (d is not null and (lower(d.name) like lower(concat('%', :keyword, '%')) "
                    + "or lower(coalesce(d.nameEn, '')) like lower(concat('%', :keyword, '%'))))")
    List<Long> findIdsByNameOrDepartmentContaining(@Param("keyword") String keyword);

    @Query("select u.id from User u where u.name = :name")
    List<Long> findIdsByName(@Param("name") String name);
}
