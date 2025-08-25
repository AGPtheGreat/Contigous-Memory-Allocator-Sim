package lab7;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class ContigousMemoryAllocator {
	private int size; // maximum memory size in bytes (B)
	private Map<String, Partition> allocMap; // map process to partition
	private List<Partition> partList; // list of memory partitions
	// constructor

	public ContigousMemoryAllocator(int size) {
		this.size = size;
		this.allocMap = new HashMap<>();
		this.partList = new ArrayList<>();
		this.partList.add(new Partition(0, size)); // add the first hole, which is the whole memory at start up
	}

	// prints the list of available commands
	public void print_help_message() {
		// TODO: add code below
		System.out.println("RQ <process> <size> to request memory of size for the process"); // Request
		System.out.println("RL <process> to release the memory of the process"); // Release
		System.out.println("STAT to show the memory allocation status");
		System.out.println("EXIT to exit");
		System.out.println("HELP to show the available commands");
	}

	// prints the allocation map (free + allocated) in ascending order of base
	// addresses
	public void print_status() {
		// print allocated size and free memory size
		System.out.printf("Allocated: %d Free: %d\n", allocated_memory(), free_memory());
		// print list of memory partitions
		for (Partition part : partList) {
			System.out.printf("[%d-%d] %s\n", part.getBase(), part.getBase() + part.getLength() - 1,
					(part.isFree() ? "Free" : part.getProcess() + "\n"+ part.getLength() + "B"));
		}
	}

	// get the size of total allocated memory
	private int allocated_memory() {
		// TODO: add code below
		int allocated = 0;
		for (Partition part : partList) {
			if (!part.isFree()) {
				allocated += part.getLength();
			}
		}
		return allocated;
	}

	// get the size of total free memory
	private int free_memory() {
		// TODO: add code below
		int free = 0;
		for (Partition part : partList) {
			if (part.isFree()) {
				free += part.getLength();
			}
		}
		return free;
	}

	// sort the list of partitions in ascending order of base addresses
	private void order_partitions() {
		Collections.sort(partList, Comparator.comparingInt(Partition::getBase));
	}

	// implements the first fit memory allocation algorithm
	public int first_fit(String process, int size) {
		// make sure no partitions make duplicate request
		if (allocMap.containsKey(process)) {
			return -1; // duplicate request from process
		}
		// try to find first big enough free partition to allocate to process
		int alloc = -1, index = 0;
		while (index < partList.size()) {
			Partition part = partList.get(index);
			if (part.isFree() && part.getLength() >= size) { // first big enough free partition
				Partition p = new Partition(part.getBase(), size);
				p.setProcess(process);
				p.setFree(false);
				partList.add(index, p); // add partition p to list
				allocMap.put(process, p);	// add to map to prevent duplicate data
				// update current free partition
				part.setBase(part.getBase() + size);
				part.setLength(part.getLength() - size);
				if (part.getLength() == 0) {
					partList.remove(part);
				}
				alloc = size;
				break;
			} else {
				index++;
			}
		}
		return alloc; // Positive -> allocated successfully, negative -> error or insufficient...
	}

	// release the allocated memory of a process
	public int release(String process) {
		int free = -1;
		for (Partition part : partList) {
			if (!part.isFree() && part.getProcess().equals(process)) {
				part.setFree(true);	// free memory
				part.setProcess("");
				free = part.getLength();
				break;
			}
		}
		if (free < 0) {
			return free; // failed to release - not found process
		}
		merge_holes(); // merge adjacent memory partitions together
		return free;
	}

	// procedure to merge adjacent holes
	private void merge_holes() {
		order_partitions(); // sort partitions in part list in order of base address
		int i = 0; // index of first partition
		while (i < partList.size()) {
			Partition part = partList.get(i);
			if (part.isFree()) { // free partition -> try to merge with nearest free neighbor
				// another while loop for merging adjacent free neighbor partitions
				int j = i + 1;
				while (j < partList.size() && partList.get(i).isFree()) {
					if (partList.get(j).getBase() == part.getBase() + part.getLength()) {
						part.setLength(part.getLength() + partList.get(j).getLength());
						partList.remove(j);
					} else {
						break; // cannot merge -> stop
					}
				}
				i++;
			} else {
				i++; // not free -> try with next partition
			}
		}
	}

	public static void main(String[] args) {
		Scanner sc = new Scanner(System.in);
		System.out.print("Enter the total memory size (B): ");
		int memSize = sc.nextInt();
		ContigousMemoryAllocator mmu = new ContigousMemoryAllocator(memSize);
		// while loop to handle commands
		while(true) {
			String line = sc.nextLine();
			String[] cmds = line.split("\\s+");
			if(cmds[0].equalsIgnoreCase("EXIT")) {
				break;
			} else if(cmds[0].equalsIgnoreCase("HELP")) {
				mmu.print_help_message();
			} else if (cmds[0].equalsIgnoreCase("STAT")) {
				mmu.print_status();
			} else if(cmds[0].equalsIgnoreCase("RQ")) {
				String process = cmds[1];
				int size = Integer.parseInt(cmds[2]);
				if(mmu.first_fit(process, size)< 0) {
					System.out.println("Cannot allocate memory to process " + process);
				} else {
					System.out.println("Successfully allocated memory to process " + process);
				}
			} else if (cmds[0].equalsIgnoreCase("RL")) {
				try {
					String process = cmds[1];
					int size = Integer.parseInt(cmds[2]);
					if(mmu.release(process)< 0) {
						System.out.println("Cannot release allocated memory to process " + process);
					} else {
						System.out.println("Successfully released allocated memory to process " + process);
					}
				} catch(Exception e) {
					System.out.println("Invalid RL command.");
				}
			}
			System.out.print("mmu> ");
		}
	}
}
