package me.semx11.autotip.command.impl;

import cc.polyfrost.oneconfig.utils.commands.annotations.Command;
import cc.polyfrost.oneconfig.utils.commands.annotations.Description;
import cc.polyfrost.oneconfig.utils.commands.annotations.SubCommand;
import me.semx11.autotip.Autotip;
import me.semx11.autotip.chat.MessageUtil;
import me.semx11.autotip.config.Config;
import me.semx11.autotip.config.GlobalSettings;
import me.semx11.autotip.core.SessionManager;
import me.semx11.autotip.core.StatsManager;
import me.semx11.autotip.core.TaskManager;
import me.semx11.autotip.stats.StatsDaily;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Command(
		value = Autotip.MOD_ID,
		description = "Main command for Autotip mod",
		aliases = "at"
)
public class CommandAutotip {
	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("d/M/yyyy");
	private static final DateTimeFormatter SESSION_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
	private static final DateTimeFormatter WAVE_FORMAT = DateTimeFormatter.ofPattern("mm:ss");
	private final Autotip autotip;
	private final Config config;
	private final MessageUtil messageUtil;
	private final TaskManager taskManager;
	private final SessionManager manager;
	private final StatsManager stats;
	private final GlobalSettings settings;

	public CommandAutotip(Autotip autotip) {
		this.autotip = autotip;
		this.config = autotip.getConfig();
		this.messageUtil = autotip.getMessageUtil();
		this.taskManager = autotip.getTaskManager();
		this.manager = autotip.getSessionManager();
		this.stats = autotip.getStatsManager();
		this.settings = autotip.getGlobalSettings();
	}

	@SubCommand(
			aliases = {"s"}
	)
	public void stats() {
		LocalDate now = LocalDate.now();
		this.stats.get(now).print();
	}

	@SubCommand(
			aliases = {"s"}
	)
	public void stats(@Description("date") String dateRange) {
		LocalDate now = LocalDate.now();
		switch (dateRange) {
			case "d":
			case "day":
			case "daily":
			case "today":
				this.stats.get(now).print();
				break;
			case "yd":
			case "yesterday":
				this.stats.get(now.minusDays(1L)).print();
				break;
			case "w":
			case "week":
			case "weekly":
				this.stats.getRange(now.with(DayOfWeek.MONDAY), now.with(DayOfWeek.SUNDAY)).print();
				break;
			case "m":
			case "month":
			case "monthly":
				this.stats.getRange(now.withDayOfMonth(1), now.withDayOfMonth(now.lengthOfMonth())).print();
				break;
			case "y":
			case "year":
			case "yearly":
				this.stats.getRange(now.withDayOfYear(1), now.withDayOfYear(now.lengthOfYear())).print();
				break;
			case "a":
			case "all":
			case "total":
			case "life":
			case "lifetime":
				this.stats.getAll().print();
				break;
			default:
				if (dateRange.contains("-")) {
					List<LocalDate> dates = Arrays.stream(dateRange.split("-")).map(string -> {
						try {
							return LocalDate.parse(string, DATE_FORMAT);
						} catch (DateTimeParseException var2x) {
							return null;
						}
					}).filter(Objects::nonNull).limit(2L).sorted().collect(Collectors.toList());
					if (dates.size() != 2) {
						this.messageUtil.sendKey("command.stats.invalidRange");
						return;
					}

					this.stats.getRange(dates.get(0), dates.get(1)).print();
				} else if (dateRange.contains("/")) {
					try {
						LocalDate date = LocalDate.parse(dateRange, DATE_FORMAT);
						this.stats.get(date).print();
					} catch (DateTimeParseException var6) {
						this.messageUtil.sendKey("command.stats.invalidDate");
					}
				} else {
					this.messageUtil.sendKey("command.stats.usage");
				}
		}
	}

	@SubCommand(
			aliases = {"at"}
	)
	public void info() {
		StatsDaily today = this.stats.get();
		this.messageUtil
				.getKeyHelper("command.info")
				.separator()
				.sendKey("version", this.autotip.getVersion())
				.withKey("credits", context -> context.getBuilder().setHover(context.getKey("creditsHover")).send())
				.sendKey("status." + (this.config.isEnabled() ? "enabled" : "disabled"))
				.sendKey("messages", this.config.getMessageOption())
				.sendKey("tipsSent", today.getTipsSent())
				.sendKey("tipsReceived", today.getTipsReceived())
				.sendKey("statsCommand")
				.separator();
	}

	@SubCommand(
			aliases = {"m"}
	)
	public void messages() {
		this.config.nextMessageOption().save();
		this.messageUtil.sendKey("command.messages.next", this.config.getMessageOption());
	}

	@SubCommand(
			aliases = {"t"}
	)
	public void toggle() {
		if (!this.manager.isOnHypixel()) {
			this.config.toggleEnabled().save();
			this.messageUtil.getKeyHelper("command.toggle").sendKey(this.config.isEnabled() ? "enabled" : "disabled");
		} else {
			if (!this.config.isEnabled()) {
				if (!this.manager.isLoggedIn()) {
					this.taskManager.executeTask(TaskManager.TaskType.LOGIN, this.manager::login);
					this.config.setEnabled(true).save();
					this.messageUtil.sendKey("command.toggle.enabled");
				} else {
					this.messageUtil.sendKey("command.toggle.error");
				}
			} else if (this.manager.isLoggedIn()) {
				this.taskManager.executeTask(TaskManager.TaskType.LOGOUT, this.manager::logout);
				this.config.setEnabled(false).save();
				this.messageUtil.sendKey("command.toggle.disabled");
			} else {
				this.messageUtil.sendKey("command.toggle.error");
			}
		}
	}

	@SubCommand(
			aliases = {"w"}
	)
	public void wave() {
		if (!this.config.isEnabled()) {
			this.messageUtil.sendKey("error.disabled");
		} else if (!this.manager.isOnHypixel()) {
			this.messageUtil.sendKey("error.disabledHypixel");
		} else if (this.manager.getNextTipWave() == 0L) {
			this.messageUtil.sendKey("command.wave.error");
		} else {
			long t = System.currentTimeMillis();
			String next = LocalTime.MIN.plusSeconds((this.manager.getNextTipWave() - t) / 1000L + 1L).format(WAVE_FORMAT);
			String last = LocalTime.MIN.plusSeconds((t - this.manager.getLastTipWave()) / 1000L).format(WAVE_FORMAT);
			this.messageUtil.getKeyHelper("command.wave").separator().sendKey("nextWave", next).sendKey("lastWave", last).separator();
		}
	}

	@SubCommand
	public void changelog() {
		this.messageUtil
				.getKeyHelper("command.changelog")
				.separator()
				.sendKey("version", this.autotip.getVersion())
				.withKey("entry", context -> this.settings.getVersionInfo(this.autotip.getVersion()).getChangelog().forEach(xva$0 -> context.send(xva$0)))
				.separator();
	}

	@SubCommand
	public void reload() {
		try {
			this.autotip.reloadGlobalSettings();
			this.autotip.reloadLocale();
			this.messageUtil.sendKey("command.reload.success");
		} catch (IllegalStateException var2) {
			this.messageUtil.sendKey("command.reload.error");
		}
	}
}
