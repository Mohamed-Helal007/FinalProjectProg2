
import com.hospital.clinical.event.*;

public class ObserverTest {

    public static void main(String[] args) {

        HospitalEventBus bus = new HospitalEventBus();

        LowStockObserver observer =
                new LowStockObserver();

        bus.subscribe(observer);

        LowStockEvent event = new LowStockEvent(
                "MED-001",
                "Paracetamol",
                3,
                5
        );

        bus.publish(event);

        System.out.println(
                "Total alerts: " +
                observer.getAlerts().size()
        );
    }
}