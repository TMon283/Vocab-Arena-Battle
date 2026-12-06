package com.vocabarena.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AccountRulesTest {

    @Test
    void loginNameIsThreeToTwentyLowercaseLettersDigitsOrUnderscoreAndIsNormalised() {
        assertEquals("minh_2012", AccountRules.loginName("  Minh_2012 "));
        assertThrows(IllegalArgumentException.class, () -> AccountRules.loginName("ab"));
        assertThrows(IllegalArgumentException.class, () -> AccountRules.loginName("a".repeat(21)));
        assertThrows(IllegalArgumentException.class, () -> AccountRules.loginName("minh.nguyen"));
        assertThrows(IllegalArgumentException.class, () -> AccountRules.loginName("minh nguyen"));
        assertThrows(IllegalArgumentException.class, () -> AccountRules.loginName(null));
    }

    @Test
    void passwordNeedsAtLeastEightCharactersAndAtMostSeventyTwoBytes() {
        assertTrue(AccountRules.passwordOk("12345678"));
        assertFalse(AccountRules.passwordOk("1234567"));
        assertFalse(AccountRules.passwordOk(null));
        assertFalse(AccountRules.passwordOk("ê".repeat(40)), "bcrypt ignores bytes after 72");
    }

    @Test
    void nicknameAllowsVietnameseLettersDigitsAndSingleSpaces() {
        assertEquals("Bé Na 2012", AccountRules.nickname("  Bé Na 2012 "));
        assertEquals("Lửa_Đỏ", AccountRules.nickname("Lửa_Đỏ"));
        assertThrows(IllegalArgumentException.class, () -> AccountRules.nickname("A"));
        assertThrows(IllegalArgumentException.class, () -> AccountRules.nickname("x".repeat(17)));
        assertThrows(IllegalArgumentException.class, () -> AccountRules.nickname("hi<script>"));
        assertThrows(IllegalArgumentException.class, () -> AccountRules.nickname("two  spaces"));
    }

    @Test
    void nicknameWithABlockedWordIsRejectedWhateverTheCaseOrSpacing() {
        assertThrows(IllegalArgumentException.class, () -> AccountRules.nickname("Admin"));
        assertThrows(IllegalArgumentException.class, () -> AccountRules.nickname("the ADMIN 1"));
    }

    @Test
    void avatarMustBeOneOfThePresetKeys() {
        assertEquals("avatar-1", AccountRules.avatar("avatar-1"));
        assertEquals("avatar-8", AccountRules.avatar("avatar-8"));
        assertThrows(IllegalArgumentException.class, () -> AccountRules.avatar("avatar-9"));
        assertThrows(IllegalArgumentException.class, () -> AccountRules.avatar("https://evil.example/x.png"));
    }
}
