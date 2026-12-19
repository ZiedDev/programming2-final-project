package com.medicare.ui.theme;

import javafx.scene.paint.Color;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.fluentui.FluentUiRegularAL;
import org.kordamp.ikonli.fluentui.FluentUiRegularMZ;
import org.kordamp.ikonli.javafx.FontIcon;

public enum AppIcon {
    HOME(FluentUiRegularAL.HOME_24),
    PATIENTS(FluentUiRegularMZ.PATIENT_24),
    APPOINTMENTS(FluentUiRegularAL.CALENDAR_24),
    DOCTORS(FluentUiRegularMZ.STETHOSCOPE_24),
    ADD(FluentUiRegularAL.ADD_24),
    EDIT(FluentUiRegularAL.EDIT_24),
    DELETE(FluentUiRegularAL.DELETE_24),
    CHEVRON_LEFT(FluentUiRegularAL.CHEVRON_LEFT_20),
    CHEVRON_RIGHT(FluentUiRegularAL.CHEVRON_RIGHT_20),
    CHEVRON_DOWN(FluentUiRegularAL.CHEVRON_DOWN_16),
    DISMISS(FluentUiRegularAL.DISMISS_16),
    LOGOUT(FluentUiRegularMZ.SIGN_OUT_24),
    USERS(FluentUiRegularMZ.PEOPLE_TEAM_24),
    PHARMACY(FluentUiRegularAL.BRIEFCASE_24),
    BILLING(FluentUiRegularMZ.PAYMENT_24),
    CONSULTATIONS(FluentUiRegularAL.CLIPBOARD_24),
    INFO(FluentUiRegularAL.INFO_24),
    QUEUE(FluentUiRegularMZ.TEXT_BULLET_LIST_24),
    CLOCK(FluentUiRegularAL.CLOCK_24),
    TIMER(FluentUiRegularMZ.TIMER_24);

    private final Ikon ikon;

    AppIcon(Ikon ikon) {
        this.ikon = ikon;
    }

    public Icon icon() {
        return new Icon(ikon);
    }

    public Icon size(int size) {
        return icon().size(size);
    }

    public Icon color(Color color) {
        return icon().color(color);
    }

    public static class Icon extends FontIcon {
        private Icon(Ikon ikon) {
            super(ikon);
        }

        public Icon size(int size) {
            setIconSize(size);
            return this;
        }

        public Icon color(Color color) {
            setIconColor(color);
            return this;
        }
    }
}