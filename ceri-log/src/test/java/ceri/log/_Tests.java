package ceri.log;

import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;
import ceri.common.test.Testing;

/**
 * Generated test suite for ceri-log
 */
@Suite
@SelectClasses({
	// concurrent
	ceri.log.concurrent.CloseableExecutorBehavior.class, //
	ceri.log.concurrent.DispatcherBehavior.class, //
	ceri.log.concurrent.LoopingExecutorBehavior.class, //
	ceri.log.concurrent.ShutdownListenerBehavior.class, //
	// io
	ceri.log.io.LogStreamBehavior.class, //
	ceri.log.io.SelfHealingBehavior.class, //
	// json
	ceri.log.json.JsonTest.class, //
	// net
	ceri.log.net.SelfHealingTcpSocketBehavior.class, //
	ceri.log.net.SocketListenerBehavior.class, //
	// registry
	ceri.log.registry.RegistryBehavior.class, //
	ceri.log.registry.RegistryServiceBehavior.class, //
	ceri.log.registry.SimpleRegistryBehavior.class, //
	// test
	ceri.log.test.ContainerTestHelperBehavior.class, //
	ceri.log.test.LogModifierBehavior.class, //
	// util
	ceri.log.util.CloseableTrackerBehavior.class, //
	ceri.log.util.LogsTest.class, //
})
public class _Tests {
	public static void main(String... args) {
		Testing.print(_Tests.class);
	}
}
