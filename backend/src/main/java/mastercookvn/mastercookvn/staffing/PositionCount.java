package mastercookvn.mastercookvn.staffing;

import mastercookvn.mastercookvn.persistence.DomainTypes.StaffPosition;

public record PositionCount(StaffPosition position, Long count) {
}
