
import java.util.*;

enum Priority {
    PRIORITY, NORMAL
}

class Bag {
    final String id, destination;
    final Priority priority;

    Bag(String id, String destination, Priority priority) {
        if (id == null || id.isBlank() || destination == null || destination.isBlank())
            throw new IllegalArgumentException("Bag ID and destination required");
        this.id = id;
        this.destination = destination;
        this.priority = Objects.requireNonNull(priority);
    }
}

class BeltSegment {
    private boolean ready = true;
    boolean isReady() { return ready; }
    void setReady(boolean ready) { this.ready = ready; }
}

class DestinationLane {
    final String name;
    final int capacity;
    private final Queue<Bag> bags = new ArrayDeque<>();

    DestinationLane(String name, int capacity) {
        this.name = name;
        this.capacity = capacity;
    }

    boolean accept(Bag bag) {
        if (bags.size() >= capacity) return false;
        bags.offer(bag);
        System.out.println("Lane " + name + " accepted " + bag.id);
        return true;
    }

    boolean isFull() { return bags.size() >= capacity; }

    Bag release() { return bags.poll(); }
}

class Diverter {
    void divert(Bag bag, DestinationLane lane) {
        if (!lane.accept(bag))
            throw new IllegalStateException("Lane became full");
    }
}

class BaggageRouter {
    Map<String, DestinationLane> lanes = new HashMap<>();
    BeltSegment segment;
    Diverter diverter = new Diverter();
    PriorityQueue<Bag> buffer = new PriorityQueue<>(
        Comparator.comparing((Bag b) -> b.priority).thenComparing(b -> b.id));
    Set<String> seen = new HashSet<>();
    int bufferCapacity;

    BaggageRouter(BeltSegment segment, int bufferCapacity) {
        this.segment = segment;
        this.bufferCapacity = bufferCapacity;
    }

    void addLane(DestinationLane lane) {
        lanes.put(lane.name, lane);
    }

    void route(Bag bag) {
        if (!seen.add(bag.id)) {
            System.out.println("Duplicate bag " + bag.id);
            return;
        }

        DestinationLane lane = lanes.get(bag.destination);
        if (lane == null) {
            System.out.println("Invalid destination " + bag.destination);
            return;
        }

        if (segment.isReady() && !lane.isFull()) {
            diverter.divert(bag, lane);
            segment.setReady(false);
        } else {
            if (buffer.size() >= bufferCapacity) {
                System.out.println("Buffer full");
                return;
            }
            buffer.offer(bag);
            System.out.println("Buffered " + bag.id + ": destination lane full");
        }
    }

    int bufferedCount() {
        return buffer.size();
    }

    void retryBuffered() {
        while (!buffer.isEmpty() && segment.isReady()) {
            Bag bag = buffer.peek();
            DestinationLane lane = lanes.get(bag.destination);

            if (lane == null || lane.isFull()) break;

            buffer.poll();
            diverter.divert(bag, lane);
            segment.setReady(false);
        }
    }
}

class Sensor {
    BaggageRouter router;

    Sensor(BaggageRouter router) {
        this.router = router;
    }

    void detect(Bag bag) {
        System.out.println("Sensor detected " + bag.id);
        router.route(bag);
    }
}

public class Main {
    public static void main(String[] args) {
        BeltSegment segment = new BeltSegment();
        BaggageRouter router = new BaggageRouter(segment, 3);
        router.addLane(new DestinationLane("A", 2));
        router.addLane(new DestinationLane("B", 2));

        Sensor sensor = new Sensor(router);

        sensor.detect(new Bag("B101", "A", Priority.NORMAL));
        sensor.detect(new Bag("B102", "A", Priority.PRIORITY));
        sensor.detect(new Bag("B103", "B", Priority.NORMAL));
        sensor.detect(new Bag("B104", "A", Priority.NORMAL));

        System.out.println("Buffered before retry: " + router.bufferedCount());
        router.retryBuffered();
        System.out.println("Buffered after retry: " + router.bufferedCount());
    }
}
