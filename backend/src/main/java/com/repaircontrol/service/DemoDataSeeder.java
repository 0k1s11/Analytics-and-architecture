package com.repaircontrol.service;

import com.repaircontrol.domain.ObjectMember;
import com.repaircontrol.domain.ObjectRole;
import com.repaircontrol.domain.RepairObject;
import com.repaircontrol.domain.UserAccount;
import com.repaircontrol.repo.ObjectMemberRepository;
import com.repaircontrol.repo.RepairObjectRepository;
import com.repaircontrol.repo.UserAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Component
public class DemoDataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final boolean enabled;
    private final UserAccountRepository users;
    private final RepairObjectRepository objects;
    private final ObjectMemberRepository members;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(
            @Value("${app.seed.enabled}") boolean enabled,
            UserAccountRepository users,
            RepairObjectRepository objects,
            ObjectMemberRepository members,
            PasswordEncoder passwordEncoder
    ) {
        this.enabled = enabled;
        this.users = users;
        this.objects = objects;
        this.members = members;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled || users.count() > 0) {
            return;
        }
        UserAccount customer = createUser("Анна Заказчикова", "customer@demo.local", "Password123");
        UserAccount executor = createUser("Пётр Исполнителев", "executor@demo.local", "Password123");

        RepairObject object = new RepairObject();
        object.setName("Демо-квартира на Ленина");
        object.setAddress("г. Москва, ул. Ленина, д. 5, кв. 12");
        object.setDescription("Косметический ремонт двухкомнатной квартиры для демонстрации MVP");
        object.setPlannedStartDate(LocalDate.now());
        object.setPlannedEndDate(LocalDate.now().plusMonths(2));
        object.setCreatedBy(customer);
        objects.save(object);

        addMember(object, customer, ObjectRole.CUSTOMER);
        addMember(object, executor, ObjectRole.EXECUTOR);
        log.info("Seeded demo users: customer@demo.local / executor@demo.local, password=Password123");
    }

    private UserAccount createUser(String name, String email, String rawPassword) {
        UserAccount user = new UserAccount();
        user.setName(name);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        return users.save(user);
    }

    private void addMember(RepairObject object, UserAccount user, ObjectRole role) {
        ObjectMember member = new ObjectMember();
        member.setObject(object);
        member.setUser(user);
        member.setRole(role);
        members.save(member);
    }
}
