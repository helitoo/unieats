package com.example.unieats.activities.auth;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class PasswordPolicyTest {
    @Test
    public void passwordPolicy() {
        assertNull(SignupActivity.passwordProblem("Abc12!"));
        assertNotNull(SignupActivity.passwordProblem("Ab1!"));      // too short
        assertNotNull(SignupActivity.passwordProblem("abc123!"));   // no uppercase
        assertNotNull(SignupActivity.passwordProblem("ABC123!"));   // no lowercase
        assertNotNull(SignupActivity.passwordProblem("Abcdef!"));   // no digit
        assertNotNull(SignupActivity.passwordProblem("Abc1234"));   // no special
    }
}
