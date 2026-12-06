package ceri.process.linux;

import java.io.IOException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import ceri.common.test.Assert;
import ceri.common.test.TestProcess;
import ceri.common.test.Testing;

public class NmcliBehavior {
	private final String conShow = Testing.resource("nmcli-con-show.txt");
	private final String conShowId = Testing.resource("nmcli-con-show-id.txt");

	@Test
	public void shouldHaveDefaultProcessor() {
		Assert.notNull(Nmcli.of().connection());
	}

	@Test
	public void shouldNotBreachConItemEqualsContract() {
		var t = new Nmcli.Connection.Item("name", "uuid", "type", "device");
		var eq0 = new Nmcli.Connection.Item("name", "uuid", "type", "device");
		var ne0 = Nmcli.Connection.Item.NULL;
		var ne1 = new Nmcli.Connection.Item("Name", "uuid", "type", "device");
		var ne2 = new Nmcli.Connection.Item("name", "", "type", "device");
		var ne3 = new Nmcli.Connection.Item("name", "uuid", "types", "device");
		var ne4 = new Nmcli.Connection.Item("name", "uuid", "type", "dev");
		Testing.exerciseEquals(t, eq0);
		Assert.notEqualAll(t, ne0, ne1, ne2, ne3, ne4);
	}

	@Test
	public void shouldReturnNoConItemForHeaderOutputOnly() {
		Assert.ordered(Nmcli.Connection.Item.from("A  B  C"));
	}

	@Test
	public void shouldDetermineIfConItemIsNull() {
		Assert.equal(Nmcli.Connection.Item.NULL.isNull(), true);
		Assert.equal(new Nmcli.Connection.Item("", null, null, null).isNull(), false);
		Assert.equal(new Nmcli.Connection.Item(null, "", null, null).isNull(), false);
		Assert.equal(new Nmcli.Connection.Item(null, null, "", null).isNull(), false);
		Assert.equal(new Nmcli.Connection.Item(null, null, null, "").isNull(), false);
	}

	@Test
	public void shouldNotBreachConIdResultEqualsContract() {
		var t = new Nmcli.Connection.IdResult(Map.of("A", "a", "B", "--"));
		var eq0 = new Nmcli.Connection.IdResult(Map.of("A", "a", "B", "--"));
		var ne0 = Nmcli.Connection.IdResult.NULL;
		var ne1 = new Nmcli.Connection.IdResult(Map.of("A", "a", "B", ""));
		Testing.exerciseEquals(t, eq0);
		Assert.notEqualAll(t, ne0, ne1);
	}

	@Test
	public void shouldExposeConIdResultValues() {
		var t = new Nmcli.Connection.IdResult(Map.of("A", "a", "B", "--"));
		Assert.map(t.values(), "A", "a", "B", "--");
	}

	@Test
	public void shouldSkipBadConIdResultOutputLines() {
		var output = "A: a\nB\nC: --";
		Assert.map(Nmcli.Connection.IdResult.from(output).values(), "A", "a", "C", "--");
	}

	@Test
	public void shouldExecuteNmcliConShow() throws IOException {
		var p = TestProcess.processor(conShow);
		var output = p.apply(Nmcli.of()).connection().show();
		p.assertCommand("nmcli", "con", "show");
		var results = output.parse();
		Assert.ordered(results,
			new Nmcli.Connection.Item("eth1", "01fa0bf4-b6bd-484f-a9a3-2b10ff701dcd", "ethernet",
				"eth1"),
			new Nmcli.Connection.Item("eth0", "2e9f0cdd-ea2f-4b63-b146-3b9a897c9e45", "ethernet",
				"eth0"),
			new Nmcli.Connection.Item("eth2", "186053d4-9369-4a4e-87b8-d1f9a419f985", "ethernet",
				"eth2"));
		for (var item : results)
			Assert.no(item.isNull());
	}

	@Test
	public void shouldExecuteNmcliConShowId() throws IOException {
		var p = TestProcess.processor(conShowId);
		var output = p.apply(Nmcli.of()).connection().show("test");
		p.assertCommand("nmcli", "con", "show", "id", "test");
		var result = output.parse();
		Assert.equal(result.get(Nmcli.Connection.IdResult.Key.conId), "eth2");
		Assert.equal(result.get(Nmcli.Connection.IdResult.Key.conUuid),
			"186053d4-9369-4a4e-87b8-d1f9a419f985");
		Assert.equal(result.get(Nmcli.Connection.IdResult.Key.conIfaceName), "eth2");
		Assert.equal(result.get(Nmcli.Connection.IdResult.Key.conType), "802-3-ethernet");
		Assert.equal(result.get(Nmcli.Connection.IdResult.Key.genState), "activated");
		Assert.equal(result.parse(Nmcli.Connection.IdResult.Key.genVpn).toBool(), true);
		Assert.equal(result.value("connection.stable-id"), "");
		Assert.equal(result.isNull(), false);
	}

	@Test
	public void shouldExecuteNmcliConUp() throws IOException {
		var p = TestProcess.processor("output");
		var output = p.apply(Nmcli.of()).connection().up("test");
		p.assertCommand("nmcli", "con", "up", "id", "test");
		Assert.equal(output, "output");
		p = TestProcess.processor("output");
		output = p.apply(Nmcli.of()).waitSeconds(10).connection().up("test");
		p.assertCommand("nmcli", "-w", "10", "con", "up", "id", "test");
		Assert.equal(output, "output");
	}

	@Test
	public void shouldExecuteNmcliConDown() throws IOException {
		var p = TestProcess.processor("output");
		var output = p.apply(Nmcli.of()).connection().down("test");
		p.assertCommand("nmcli", "con", "down", "id", "test");
		Assert.equal(output, "output");
	}
}
